package org.benchmark;

import spoon.Launcher;
import spoon.reflect.CtModel;
import spoon.reflect.code.CtInvocation;
import spoon.reflect.declaration.CtType;
import spoon.reflect.reference.CtExecutableReference;

import java.util.ArrayList;
import java.util.List;

public class SpoonProcessor {
    private final String filePath;
    private final List<String> jars;
    private int methodCount = 0;
    private int methodCallCount = 0;
    private long parseTime;
    private boolean supportsTypeResolution;
    private boolean supportsLexicalPreservation;
    private final List<MethodResolutionResult> resolutionResults = new ArrayList<>();

    public SpoonProcessor(String filePath, List<String> jars) {
        this.filePath = filePath;
        this.jars = (jars != null) ? jars : new ArrayList<>();
    }

    public long parseAndAnalyze() {
        long startTime = System.nanoTime();

        Launcher launcher = new Launcher();
        launcher.addInputResource(filePath);

        launcher.getEnvironment().setAutoImports(true);
        launcher.getEnvironment().setCommentEnabled(true);
        launcher.getEnvironment().setIgnoreDuplicateDeclarations(true);
        // launcher.getEnvironment().setComplianceLevel(11); // Optional if you're targeting a specific Java version

        boolean usingClasspath = false;

        // Step 1: Try with classpath if jars are provided
        if (!jars.isEmpty()) {
            launcher.getEnvironment().setNoClasspath(false);
            launcher.getEnvironment().setSourceClasspath(jars.toArray(new String[0]));
            usingClasspath = true;
            System.out.println("[Spoon] Using classpath with provided JARs:");
            jars.forEach(jar -> System.out.println("   -> " + jar));
        } else {
            launcher.getEnvironment().setNoClasspath(true);
            System.out.println("[Spoon] No JARs provided. Using noClasspath=true mode.");
        }

        CtModel model = null;
        try {
            launcher.buildModel(); // first attempt
            model = launcher.getModel();
        } catch (Throwable e) { // CATCH AssertionError and others
            if (usingClasspath) {
                System.err.println("[Spoon] ❌ Classpath mode failed. Retrying with noClasspath=true...");

                // FULL reset of launcher
                launcher = new Launcher();
                launcher.addInputResource(filePath);

                launcher.getEnvironment().setNoClasspath(true);
                launcher.getEnvironment().setAutoImports(true);
                launcher.getEnvironment().setCommentEnabled(true);
                launcher.getEnvironment().setIgnoreDuplicateDeclarations(true);

                try {
                    launcher.buildModel(); // retry
                    model = launcher.getModel();
                } catch (Throwable fallbackEx) {
                    System.err.println("[Spoon] ❌ Failed even in noClasspath mode.");
                    fallbackEx.printStackTrace();
                    return -1;
                }

            } else {
                System.err.println("[Spoon] ❌ Failed in noClasspath mode.");
                e.printStackTrace();
                return -1;
            }
        }



        methodCount = 0;
        methodCallCount = 0;
        supportsTypeResolution = true;
        supportsLexicalPreservation = false;
        resolutionResults.clear();

        for (CtType<?> type : model.getAllTypes()) {
            methodCount += type.getMethods().size();
        }

        List<CtInvocation<?>> methodCalls = model.getElements(e -> e instanceof CtInvocation);
        methodCallCount = methodCalls.size();

        for (CtInvocation<?> invocation : methodCalls) {
            try {
                CtExecutableReference<?> execRef = invocation.getExecutable();
                String qualifiedSignature = execRef.getSignature();
                if (execRef.getDeclaringType() != null) {
                    qualifiedSignature = execRef.getDeclaringType().getQualifiedName() + "#" + qualifiedSignature;
                }
                System.out.println("[Spoon] Resolved method: " + qualifiedSignature);
                resolutionResults.add(new MethodResolutionResult(invocation.toString(), qualifiedSignature, true));
            } catch (Exception e) {
                System.out.println("[Spoon] Could not resolve method: " + invocation + " -> " + e.getMessage());
                resolutionResults.add(new MethodResolutionResult(invocation.toString(), e.getMessage(), false));
            }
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
