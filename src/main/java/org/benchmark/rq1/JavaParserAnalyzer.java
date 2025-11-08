package org.benchmark.rq1;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.expr.*;
import com.github.javaparser.ast.type.ArrayType;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.resolution.declarations.ResolvedConstructorDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;

import com.github.javaparser.symbolsolver.resolution.typesolvers.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

import static org.benchmark.rq1.Kind.*;

public final class JavaParserAnalyzer {

    public static final class Result {
        public final List<Occurrence> occurrences = new ArrayList<>();
        public final List<String> unresolvedDiagnostics = new ArrayList<>();
    }

    public Result runProject(Path projectDir, List<String> sourceRoots, List<Path> classpathJars) throws Exception {
        // Gather files
        List<Path> files = new ArrayList<>();
        for (String r : sourceRoots) {
            Path root = projectDir.resolve(r);
            if (!Files.isDirectory(root)) continue;
            try (var s = Files.walk(root)) {
                s.filter(p -> p.toString().endsWith(".java"))
                        .filter(p -> !p.getFileName().toString().equals("module-info.java"))
                        .filter(p -> !p.toString().contains("/generated/"))
                        .forEach(files::add);
            }
        }

        CombinedTypeSolver solver = new CombinedTypeSolver(new ReflectionTypeSolver(false));
        for (String r : sourceRoots) {
            Path root = projectDir.resolve(r);
            if (Files.isDirectory(root)) solver.add(new JavaParserTypeSolver(root));
        }
        if (classpathJars != null) {
            for (Path jar : classpathJars) {
                if (Files.isRegularFile(jar)) solver.add(new JarTypeSolver(jar.toString()));
            }
        }

        ParserConfiguration cfg = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_11)
                .setSymbolResolver(new JavaSymbolSolver(solver));
        JavaParser jp = new JavaParser(cfg);

        Result result = new Result();
        StringBuilder log = new StringBuilder();

        for (Path f : files) {
            String rel = projectDir.relativize(f).toString();
            CompilationUnit cu = jp.parse(f).getResult().orElse(null);
            if (cu == null) continue;

            // Methods
            for (MethodCallExpr m : cu.findAll(MethodCallExpr.class)) {
                boolean ok = resolveMethod(m, log);
                result.occurrences.add(new Occurrence(METHOD_INVOCATION, rel, line(m), col(m), ok, ok?null:lastLogLine(log)));
            }
            // Ctors
            for (ObjectCreationExpr c : cu.findAll(ObjectCreationExpr.class)) {
                boolean ok = resolveCtor(c, log);
                result.occurrences.add(new Occurrence(CONSTRUCTOR_CALL, rel, line(c), col(c), ok, ok?null:lastLogLine(log)));
            }
            // Field accesses
            for (FieldAccessExpr fa : cu.findAll(FieldAccessExpr.class)) {
                boolean ok = resolveFieldAccess(fa, log);
                result.occurrences.add(new Occurrence(FIELD_ACCESS, rel, line(fa), col(fa), ok, ok?null:lastLogLine(log)));
            }
            // Static fields often appear as NameExpr
            for (NameExpr ne : cu.findAll(NameExpr.class)) {
                Boolean ok = resolveNameAsField(ne, log);
                if (ok != null) {
                    result.occurrences.add(new Occurrence(FIELD_ACCESS, rel, line(ne), col(ne), ok, ok?null:lastLogLine(log)));
                }
            }
            // Types
            for (ClassOrInterfaceType t : cu.findAll(ClassOrInterfaceType.class)) {
                boolean ok = resolveType(t, log);
                result.occurrences.add(new Occurrence(TYPE_REFERENCE, rel, line(t), col(t), ok, ok?null:lastLogLine(log)));
            }
            for (ArrayType t : cu.findAll(ArrayType.class)) {
                // Arrays of primitives are trivially resolved; for reference arrays, JP still resolves element type
                boolean ok = true;
                result.occurrences.add(new Occurrence(TYPE_REFERENCE, rel, line(t), col(t), ok, null));
            }
            for (CatchClause cc : cu.findAll(CatchClause.class)) {
                Type t = cc.getParameter().getType();
                boolean ok = resolveAnyType(t, log);
                result.occurrences.add(new Occurrence(TYPE_REFERENCE, rel, line(t), col(t), ok, ok?null:lastLogLine(log)));
            }
        }

        if (log.length() > 0) {
            for (String line : log.toString().split("\n")) {
                if (!line.isBlank()) result.unresolvedDiagnostics.add(line);
            }
        }
        return result;
    }


    // --- METHODS ---
    private static boolean resolveMethod(MethodCallExpr m, StringBuilder log) {
        try {
            ResolvedMethodDeclaration r = m.resolve();
            return r != null;
        } catch (StackOverflowError e) {
            log.append("METHOD ").append(m.toString())
                    .append(" :: StackOverflowError during resolution (likely recursive generics).")
                    .append("\n");
            return false;
        } catch (RuntimeException e) { // UnsolvedSymbolException, AmbiguousMethodCallException, etc.
            log.append("METHOD ").append(m.toString()).append(" :: ")
                    .append(e.getClass().getSimpleName()).append(": ").append(safeMsg(e))
                    .append("\n");
            return false;
        } catch (Error e) { // any other VM error
            log.append("METHOD ").append(m.toString()).append(" :: ")
                    .append(e.getClass().getSimpleName()).append(": ").append(safeMsg(e))
                    .append("\n");
            return false;
        }
    }


    // --- CONSTRUCTORS ---
    private static boolean resolveCtor(ObjectCreationExpr c, StringBuilder log) {
        try {
            ResolvedConstructorDeclaration r = c.resolve();
            return r != null;
        } catch (StackOverflowError e) {
            log.append("CTOR ").append(c.toString())
                    .append(" :: StackOverflowError during resolution (likely recursive generics).")
                    .append("\n");
            return false;
        } catch (RuntimeException e) {
            log.append("CTOR ").append(c.toString()).append(" :: ")
                    .append(e.getClass().getSimpleName()).append(": ").append(safeMsg(e))
                    .append("\n");
            return false;
        } catch (Error e) {
            log.append("CTOR ").append(c.toString()).append(" :: ")
                    .append(e.getClass().getSimpleName()).append(": ").append(safeMsg(e))
                    .append("\n");
            return false;
        }
    }



    // --- FIELD ACCESSES like a.b ---
    private static boolean resolveFieldAccess(FieldAccessExpr fa, StringBuilder log) {
        try {
            ResolvedValueDeclaration r = fa.resolve();
            return r != null && r.isField();
        } catch (StackOverflowError e) {
            log.append("FIELD ").append(fa.toString())
                    .append(" :: StackOverflowError during resolution (likely recursive generics).")
                    .append("\n");
            return false;
        } catch (RuntimeException e) {
            log.append("FIELD ").append(fa.toString()).append(" :: ")
                    .append(e.getClass().getSimpleName()).append(": ").append(safeMsg(e))
                    .append("\n");
            return false;
        } catch (Error e) {
            log.append("FIELD ").append(fa.toString()).append(" :: ")
                    .append(e.getClass().getSimpleName()).append(": ").append(safeMsg(e))
                    .append("\n");
            return false;
        }
    }



    // --- NAME EXPR that might be a static field (we keep your "null means ignore" contract) ---
    private static Boolean resolveNameAsField(NameExpr ne, StringBuilder log) {
        try {
            ResolvedValueDeclaration r = ne.resolve();
            if (r.isField()) return true;
            return null; // not a field → don't count
        } catch (StackOverflowError e) {
            // Treat as unresolved field so it can appear in side-by-side logs if Spoon also fails
            log.append("FIELD ").append(ne.toString())
                    .append(" :: StackOverflowError during resolution (likely recursive generics).")
                    .append("\n");
            return false;
        } catch (RuntimeException e) {
            // stay consistent with your original behavior (ignore non-field NameExpr),
            // but if you DO want the error logged as a field attempt, replace 'return null' with the block below.
            return null;
        } catch (Error e) {
            // be safe; ignore to avoid aborting the run
            return null;
        }
    }


    // --- TYPE REFERENCES (ClassOrInterfaceType, catch types, etc.) ---
    private static boolean resolveType(Type t, StringBuilder log) {
        try {
            return t.resolve() != null;
        } catch (StackOverflowError e) {
            log.append("TYPE ").append(t.toString())
                    .append(" :: StackOverflowError during resolution (likely recursive generics).")
                    .append("\n");
            return false;
        } catch (RuntimeException e) {
            log.append("TYPE ").append(t.toString()).append(" :: ")
                    .append(e.getClass().getSimpleName()).append(": ").append(safeMsg(e))
                    .append("\n");
            return false;
        } catch (Error e) {
            log.append("TYPE ").append(t.toString()).append(" :: ")
                    .append(e.getClass().getSimpleName()).append(": ").append(safeMsg(e))
                    .append("\n");
            return false;
        }
    }

    private static boolean resolveAnyType(Type t, StringBuilder log) { return resolveType(t, log); }


    private static int line(Node n) { return n.getRange().map(r -> r.begin.line).orElse(-1); }
    private static int col(Node n)  { return n.getRange().map(r -> r.begin.column).orElse(-1); }

    private static String lastLogLine(StringBuilder log) {
        int i = log.lastIndexOf("\n");
        if (i == -1) return log.toString();
        String s = log.substring(i + 1);
        return s.isBlank() ? null : s;
    }

    private static String safeMsg(Throwable e) {
        String m = e.getMessage();
        if (m == null || m.isBlank()) return "<no message>";
        // JP messages can include long classpaths; trim a bit if you want:
        return m.length() > 500 ? m.substring(0, 500) + " ..." : m;
    }

}
