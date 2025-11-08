package org.benchmark;

import javax.swing.*;
import java.util.List;
import java.util.concurrent.CountDownLatch;

public class BenchmarkRunner {
    public static void runBenchmark(String filePath,List<String> packageRoots, List<String> jars ) throws InterruptedException {
        SpoonProcessor spoonProcessor = new SpoonProcessor(filePath, jars);
        JavaParserProcessor javaParserProcessor = new JavaParserProcessor(filePath,packageRoots,jars);

        long javaParserTime = javaParserProcessor.parseAndAnalyze();
        int javaParserMethods = javaParserProcessor.getMethodCount();
        int javaParserMethodCalls = javaParserProcessor.getMethodCallCount();
        boolean javaParserSupportsTypeResolution = javaParserProcessor.supportsTypeResolution();
        boolean javaParserSupportsLexicalPreservation = javaParserProcessor.supportsLexicalPreservation();
        List<JavaParserProcessor.MethodResolutionResult> javaParserResults = javaParserProcessor.getResolutionResults();

        long spoonTime = spoonProcessor.parseAndAnalyze();
        int spoonMethods = spoonProcessor.getMethodCount();
        int spoonMethodCalls = spoonProcessor.getMethodCallCount();
        boolean spoonSupportsTypeResolution = spoonProcessor.supportsTypeResolution();
        boolean spoonSupportsLexicalPreservation = spoonProcessor.supportsLexicalPreservation();
        List<SpoonProcessor.MethodResolutionResult> spoonResults = spoonProcessor.getResolutionResults();

        CountDownLatch latch = new CountDownLatch(1);

        SwingUtilities.invokeLater(() -> {
            JFrame frame = GraphicalView.displayResults(
                    spoonTime, javaParserTime,
                    spoonMethods, javaParserMethods,
                    spoonMethodCalls, javaParserMethodCalls,
                    spoonSupportsTypeResolution, javaParserSupportsTypeResolution,
                    spoonSupportsLexicalPreservation, javaParserSupportsLexicalPreservation,
                    spoonResults, javaParserResults
            );

            frame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                    latch.countDown();
                }
            });
        });

        latch.await();
    }
}
