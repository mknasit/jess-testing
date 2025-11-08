package org.benchmark.rq1;

import spoon.Launcher;
import spoon.reflect.CtModel;
import spoon.reflect.code.CtConstructorCall;
import spoon.reflect.code.CtFieldAccess;
import spoon.reflect.code.CtInvocation;
import spoon.reflect.declaration.CtClass;
import spoon.reflect.declaration.CtElement;
import spoon.reflect.declaration.CtEnum;
import spoon.reflect.declaration.CtType;
import spoon.reflect.reference.CtExecutableReference;
import spoon.reflect.reference.CtTypeReference;
import spoon.support.sniper.SniperJavaPrettyPrinter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import spoon.reflect.visitor.filter.TypeFilter;
// + these if not already:
import static org.benchmark.rq1.Kind.*;

public final class SpoonAnalyzer {

    public static final class Result {
        public final List<Occurrence> occurrences = new ArrayList<>();
        public final List<String> unresolvedDiagnostics = new ArrayList<>();
    }

    public Result runProject(Path projectDir, List<String> sourceRoots, List<Path> classpathJars) throws Exception {
        Launcher launcher = new Launcher();
        launcher.getEnvironment().setComplianceLevel(11);
        launcher.getEnvironment().setAutoImports(true);
        launcher.getEnvironment().setPrettyPrinterCreator(() -> new SniperJavaPrettyPrinter(launcher.getEnvironment()));

        boolean useClasspath = classpathJars != null && !classpathJars.isEmpty();
        launcher.getEnvironment().setNoClasspath(!useClasspath);
        if (useClasspath) {
            String sep = System.getProperty("path.separator");
            String cp = classpathJars.stream().map(Path::toString).collect(Collectors.joining(sep));
            launcher.getEnvironment().setSourceClasspath(cp.split(sep));
        }

        for (String root : sourceRoots) {
            Path rootPath = projectDir.resolve(root);
            if (Files.isDirectory(rootPath)) launcher.addInputResource(rootPath.toString());
        }

        CtModel model = launcher.buildModel();

        Result result = new Result();
        StringBuilder log = new StringBuilder();

        for (CtType<?> type : model.getAllTypes()) {
            Path file = type.getPosition().isValidPosition() ? type.getPosition().getFile().toPath() : null;
            String rel = (file != null && file.startsWith(projectDir)) ? projectDir.relativize(file).toString() : "(unknown)";

            // Methods
            for (CtInvocation<?> inv : type.getElements(new TypeFilter<>(CtInvocation.class))) {
                addMethodOccurrence(inv, rel, result, log);
            }

// Ctors
            for (CtConstructorCall<?> cc : type.getElements(new TypeFilter<>(CtConstructorCall.class))) {
                addCtorOccurrence(cc, rel, result, log);
            }

// Fields
            for (CtFieldAccess<?> fa : type.getElements(new TypeFilter<>(CtFieldAccess.class))) {
                addFieldOccurrence(fa, rel, result, log);
            }

// Types
            for (CtTypeReference<?> tr : type.getElements(new TypeFilter<>(CtTypeReference.class))) {
                addTypeOccurrence(tr, rel, result, log);
            }
        }

        if (log.length() > 0) {
            for (String line : log.toString().split("\n")) {
                if (!line.isBlank()) result.unresolvedDiagnostics.add(line);
            }
        }
        return result;
    }

    private static void addMethodOccurrence(CtInvocation<?> inv, String rel, Result r, StringBuilder log) {
        int line = posLine(inv), col = posCol(inv);
        boolean ok = resolveMethod(inv, log);
        r.occurrences.add(new Occurrence(METHOD_INVOCATION, rel, line, col, ok, ok ? null : lastLogLine(log)));
    }
    private static void addCtorOccurrence(CtConstructorCall<?> cc, String rel, Result r, StringBuilder log) {
        int line = posLine(cc), col = posCol(cc);
        boolean ok = resolveCtor(cc, log);
        r.occurrences.add(new Occurrence(CONSTRUCTOR_CALL, rel, line, col, ok, ok ? null : lastLogLine(log)));
    }
    private static void addFieldOccurrence(CtFieldAccess<?> fa, String rel, Result r, StringBuilder log) {
        int line = posLine(fa), col = posCol(fa);
        boolean ok = resolveField(fa, log);
        r.occurrences.add(new Occurrence(FIELD_ACCESS, rel, line, col, ok, ok ? null : lastLogLine(log)));
    }
    private static void addTypeOccurrence(CtTypeReference<?> tr, String rel, Result r, StringBuilder log) {
        int line = posLine(tr), col = posCol(tr);
        boolean ok = resolveType(tr, log);
        r.occurrences.add(new Occurrence(TYPE_REFERENCE, rel, line, col, ok, ok ? null : lastLogLine(log)));
    }

    private static int posLine(spoon.reflect.cu.SourcePosition p) { return (p!=null && p.isValidPosition()) ? p.getLine() : -1; }
    private static int posCol(spoon.reflect.cu.SourcePosition p)  { return (p!=null && p.isValidPosition()) ? p.getColumn() : -1; }

    private static int posLine(spoon.reflect.declaration.CtElement e) { return posLine(e.getPosition()); }
    private static int posCol(spoon.reflect.declaration.CtElement e)  { return posCol(e.getPosition()); }

    private static boolean resolveMethod(CtInvocation<?> inv, StringBuilder log) {
        try {
            CtExecutableReference<?> ref = inv.getExecutable();

            CtTypeReference<?> decl = ref.getDeclaringType();
            if (decl == null) {
                log.append("METHOD ").append(inv.toString())
                        .append(" :: decl-type-missing (no declaring type at call site)\n");
                return false;
            }

            // 🔒 guard the executableDeclaration lookup (this is where Spoon SOEs occur)
            var execDecl = spoonGuard("METHOD", inv, ref::getExecutableDeclaration, log);
            if (execDecl != null) return true;

            // 🔒 guard the typeDeclaration lookup too (second hot spot from your stacktrace)
            CtType<?> declType = spoonGuard("TYPE", decl, decl::getTypeDeclaration, log);
            if (declType != null) {
                int arity = (ref.getParameters() != null) ? ref.getParameters().size() : inv.getArguments().size();
                boolean ok = declType.getMethodsByName(ref.getSimpleName()).stream()
                        .anyMatch(m -> m.getParameters().size() == arity);
                if (!ok) {
                    log.append("METHOD ").append(inv.toString())
                            .append(" :: not-found ").append(decl.getQualifiedName())
                            .append("#").append(ref.getSimpleName()).append("/").append(arity)
                            .append("\n");
                }
                return ok;
            } else {
                log.append("METHOD ").append(inv.toString())
                        .append(" :: decl-type-unavailable ").append(decl.getQualifiedName())
                        .append(" (not in model/classpath)\n");
                return false;
            }
        } catch (Exception e) {
            log.append("METHOD ").append(inv.toString())
                    .append(" :: ").append(e.getClass().getSimpleName())
                    .append(": ").append(safeMsg(e)).append("\n");
            return false;
        }
    }



    private static boolean resolveCtor(CtConstructorCall<?> cc, StringBuilder log) {
        try {
            CtExecutableReference<?> ref = cc.getExecutable();

            CtTypeReference<?> decl = ref.getDeclaringType();
            if (decl == null) {
                log.append("CTOR ").append(cc.toString())
                        .append(" :: decl-type-missing (no declaring type at site)\n");
                return false;
            }

            // 🔒 guard the executableDeclaration lookup
            var execDecl = spoonGuard("CTOR", cc, ref::getExecutableDeclaration, log);
            if (execDecl != null) return true;

            // 🔒 guard the typeDeclaration lookup
            CtType<?> declType = spoonGuard("TYPE", decl, decl::getTypeDeclaration, log);
            if (declType != null) {
                int arity = (ref.getParameters() != null) ? ref.getParameters().size() : cc.getArguments().size();
                boolean ok = false;

                if (declType instanceof CtClass) {
                    ok = ((CtClass<?>) declType).getConstructors().stream()
                            .anyMatch(c -> c.getParameters().size() == arity);
                } else if (declType instanceof CtEnum) {
                    ok = ((CtEnum<?>) declType).getConstructors().stream()
                            .anyMatch(c -> c.getParameters().size() == arity);
                } // interfaces/annotations → no ctors → ok stays false

                if (!ok) {
                    log.append("CTOR ").append(cc.toString())
                            .append(" :: not-found ").append(decl.getQualifiedName())
                            .append("/").append(arity).append("\n");
                }
                return ok;
            } else {
                log.append("CTOR ").append(cc.toString())
                        .append(" :: decl-type-unavailable ").append(decl.getQualifiedName())
                        .append(" (not in model/classpath)\n");
                return false;
            }
        } catch (Exception e) {
            log.append("CTOR ").append(cc.toString())
                    .append(" :: ").append(e.getClass().getSimpleName())
                    .append(": ").append(safeMsg(e)).append("\n");
            return false;
        }
    }

    static boolean resolveField(CtFieldAccess<?> fa, StringBuilder log) {
        var ref = fa.getVariable();
        var decl = spoonGuard("FIELD", fa, ref::getFieldDeclaration, log);
        return decl != null;
    }

    // type reference
    static boolean resolveType(CtTypeReference<?> tref, StringBuilder log) {
        var decl = spoonGuard("TYPE", tref, tref::getTypeDeclaration, log);
        return decl != null;
    }



    private static String lastLogLine(StringBuilder log) {
        int i = log.lastIndexOf("\n");
        if (i == -1) return log.toString();
        String s = log.substring(i + 1);
        return s.isBlank() ? null : s;
    }

    private static String safeMsg(Throwable e) {
        String m = e.getMessage();
        if (m == null || m.isBlank()) return "<no message>";
        return m.length() > 500 ? m.substring(0, 500) + " ..." : m;
    }



    private static <T> T spoonGuard(String kind, CtElement where, Supplier<T> op, StringBuilder log) {
        try {
            return op.get();
        } catch (StackOverflowError e) {
            log.append(kind).append(' ')
                    .append(where == null ? "<unknown>" : where.toString())
                    .append(" :: StackOverflowError during Spoon resolution (likely recursive generics).")
                    .append('\n');
            return null;
        } catch (Error e) { // any other VM error from Spoon resolution
            log.append(kind).append(' ')
                    .append(where == null ? "<unknown>" : where.toString())
                    .append(" :: ").append(e.getClass().getSimpleName())
                    .append(": ").append(String.valueOf(e.getMessage()))
                    .append('\n');
            return null;
        } catch (RuntimeException e) {
            // keep logging runtime problems too
            log.append(kind).append(' ')
                    .append(where == null ? "<unknown>" : where.toString())
                    .append(" :: ").append(e.getClass().getSimpleName())
                    .append(": ").append(String.valueOf(e.getMessage()))
                    .append('\n');
            return null;
        }
    }

}
