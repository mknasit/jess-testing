package org.benchmark;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class GraphicalView {

    public static JFrame displayResults(long spoonTime, long javaParserTime, int spoonMethods, int javaParserMethods,
                                        int spoonMethodCalls, int javaParserMethodCalls,
                                        boolean spoonTypeResolution, boolean javaParserTypeResolution,
                                        boolean spoonLexical, boolean javaParserLexical,
                                        List<SpoonProcessor.MethodResolutionResult> spoonResults,
                                        List<JavaParserProcessor.MethodResolutionResult> javaParserResults) {

        JFrame frame = new JFrame("Spoon vs JavaParser - Performance Analysis");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(800, 600);
        frame.setLayout(new BorderLayout());

        String[] columnNames = {"Metric", "Spoon", "JavaParser"};
        Object[][] data = {
                {"Processing Time (ms)", spoonTime, javaParserTime},
                {"Methods Found", spoonMethods, javaParserMethods},
                {"Method Calls Found", spoonMethodCalls, javaParserMethodCalls},
                {"Supports Type Resolution", spoonTypeResolution ? "Yes" : "No", javaParserTypeResolution ? "Yes" : "No"},
                {"Supports Lexical Preservation", spoonLexical ? "Yes" : "No", javaParserLexical ? "Yes" : "No"}
        };

        JTable summaryTable = new JTable(new DefaultTableModel(data, columnNames));
        summaryTable.setRowHeight(30);
        summaryTable.setFont(new Font("Arial", Font.PLAIN, 14));
        JScrollPane summaryScrollPane = new JScrollPane(summaryTable);

        // ========== Method Call Comparison Tables ==========
        String[] resolutionCols = {"Method Call", "Status", "Details"};

        JTable spoonTable = new JTable(buildResolutionTableModel(spoonResults, resolutionCols));
        JTable javaParserTable = new JTable(buildResolutionTableModel(javaParserResults, resolutionCols));

        spoonTable.setRowHeight(24);
        javaParserTable.setRowHeight(24);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Summary", summaryScrollPane);
        tabbedPane.addTab("Spoon Method Resolutions", new JScrollPane(spoonTable));
        tabbedPane.addTab("JavaParser Method Resolutions", new JScrollPane(javaParserTable));

        frame.add(tabbedPane, BorderLayout.CENTER);
        frame.setVisible(true);

        return frame;
    }

    private static DefaultTableModel buildResolutionTableModel(List<?> results, String[] columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        for (Object obj : results) {
            if (obj instanceof SpoonProcessor.MethodResolutionResult) {
                SpoonProcessor.MethodResolutionResult res = (SpoonProcessor.MethodResolutionResult) obj;
                model.addRow(new Object[]{
                        res.getMethodCall(),
                        res.isResolved() ? "Resolved" : "Unresolved",
                        res.getResult()
                });
            } else if (obj instanceof JavaParserProcessor.MethodResolutionResult) {
                JavaParserProcessor.MethodResolutionResult res = (JavaParserProcessor.MethodResolutionResult) obj;
                model.addRow(new Object[]{
                        res.getMethodCall(),
                        res.isResolved() ? "Resolved" : "Unresolved",
                        res.getResult()
                });
            }
        }
        return model;
    }
}
