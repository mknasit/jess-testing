package org.benchmark;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.resolution.SymbolResolver;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.javaparsermodel.JavaParserFacade;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JarTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JavaParserTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JavaParserProcessor {
    private final String filePath;
    private final List<String> packageRoots;
    private final List<String> jars;

    private int methodCount = 0;
    private int methodCallCount = 0;
    private long parseTime;
    private boolean supportsTypeResolution;
    private boolean supportsLexicalPreservation;
    private List<MethodResolutionResult> resolutionResults = new ArrayList<>();

    /**
     * Constructor with support for optional source roots and jar paths.
     * If not provided, it falls back to the default config like before.
     */
    public JavaParserProcessor(String filePath, List<String> packageRoots, List<String> jars) {
        this.filePath = filePath;
        this.packageRoots = (packageRoots != null) ? packageRoots : new ArrayList<>();
        this.jars = (jars != null) ? jars : new ArrayList<>();
    }

    public long parseAndAnalyze() {
        long startTime = System.nanoTime();

        try (FileInputStream in = new FileInputStream(new File(filePath))) {
            CombinedTypeSolver typeSolver = new CombinedTypeSolver();
            typeSolver.add(new ReflectionTypeSolver());

            if (packageRoots.isEmpty()) {

                typeSolver.add(new JavaParserTypeSolver(new File("/Users/mitul/Documents/study/Thesis/partial compilation/JessTesting/src/test/resources/classes")));
            } else {
                for (String root : packageRoots) {
                    typeSolver.add(new JavaParserTypeSolver(Paths.get(root)));
                }
            }

            for (String jar : jars) {
                try {
                    typeSolver.add(new JarTypeSolver(Paths.get(jar)));
                } catch (IOException e) {
                    System.err.println("Failed to load JarTypeSolver for: " + jar);
                }
            }

            SymbolResolver sym = new JavaSymbolSolver(typeSolver);
            ParserConfiguration conf = new ParserConfiguration()
                    .setSymbolResolver(sym)
                    .setLexicalPreservationEnabled(true)
                    .setStoreTokens(true);

            JavaParser parser = new JavaParser(conf);
            Optional<CompilationUnit> optCu = parser.parse(in).getResult();

            methodCount = 0;
            methodCallCount = 0;
            supportsTypeResolution = true;
            supportsLexicalPreservation = true;
            resolutionResults.clear();

            if (optCu.isPresent()) {
                CompilationUnit cu = optCu.get();
                List<MethodDeclaration> methods = cu.findAll(MethodDeclaration.class);
                methodCount = methods.size();

                List<MethodCallExpr> methodCalls = cu.findAll(MethodCallExpr.class);
                methodCallCount = methodCalls.size();

                JavaParserFacade facade = JavaParserFacade.get(typeSolver);

                for (MethodCallExpr methodCall : methodCalls) {
                    try {
                        ResolvedMethodDeclaration resolvedMethod = facade.solve(methodCall).getCorrespondingDeclaration();
                        System.out.println("[JavaParser] Resolved method: " + resolvedMethod.getQualifiedSignature());
                        resolutionResults.add(new MethodResolutionResult(methodCall.toString(), resolvedMethod.getQualifiedSignature(), true));
                    } catch (Exception e) {
                        System.out.println("[JavaParser] Could not resolve method: " + methodCall + " -> " + e.getMessage());
                        resolutionResults.add(new MethodResolutionResult(methodCall.toString(), e.getMessage(), false));
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        long endTime = System.nanoTime();
        parseTime = (endTime - startTime) / 1_000_000;
        return parseTime;
    }

    public int getMethodCount() {
        return methodCount;
    }

    public int getMethodCallCount() {
        return methodCallCount;
    }

    public boolean supportsTypeResolution() {
        return supportsTypeResolution;
    }

    public boolean supportsLexicalPreservation() {
        return supportsLexicalPreservation;
    }

    public List<MethodResolutionResult> getResolutionResults() {
        return resolutionResults;
    }

    public static class MethodResolutionResult {
        private final String methodCall;
        private final String result;
        private final boolean resolved;

        public MethodResolutionResult(String methodCall, String result, boolean resolved) {
            this.methodCall = methodCall;
            this.result = result;
            this.resolved = resolved;
        }

        public String getMethodCall() {
            return methodCall;
        }

        public String getResult() {
            return result;
        }

        public boolean isResolved() {
            return resolved;
        }

        @Override
        public String toString() {
            return "[Call: " + methodCall + ", " + (resolved ? "Resolved: " : "Unresolved: ") + result + "]";
        }
    }
}
