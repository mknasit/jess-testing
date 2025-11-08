package org.benchmark.rq1;

import com.fasterxml.jackson.core.type.TypeReference;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

import static org.benchmark.rq1.Kind.*;

public final class ProjectRunner {

    private final Path repoRoot;     // JessTesting root (System.getProperty("user.dir"))
    private final Path resourcesRoot;// src/test/resources
    private final Path resultsRoot;  // src/test/resources/results

    public ProjectRunner(Path repoRoot) {
        this.repoRoot = repoRoot.toAbsolutePath().normalize();
        this.resourcesRoot = this.repoRoot.resolve("src/test/resources");
        this.resultsRoot = this.resourcesRoot.resolve("results");
    }

    public Map<String,Object> runOneold(ProjectConfig cfg) throws Exception {
        Path projectDir = repoRoot.resolve(cfg.projectDir).normalize();

        List<Path> classpath = (cfg.classpathJars == null ? List.<String>of() : cfg.classpathJars)
                .stream().map(projectDir::resolve).collect(Collectors.toList());

        // Analyze with Spoon
        SpoonAnalyzer.Result sp = new SpoonAnalyzer().runProject(projectDir, cfg.sourceRoots, classpath);
        // Analyze with JavaParser
        JavaParserAnalyzer.Result jp = new JavaParserAnalyzer().runProject(projectDir, cfg.sourceRoots, classpath);

        // Build maps: occurrenceId -> resolved?
        Map<String, Boolean> spoonMap = new HashMap<>();
        for (Occurrence o : sp.occurrences) spoonMap.put(o.occurrenceId, o.resolved);
        Map<String, Boolean> jpMap = new HashMap<>();
        for (Occurrence o : jp.occurrences) jpMap.put(o.occurrenceId, o.resolved);


        // Counters
        ToolCounts spoonCounts = new ToolCounts();
        ToolCounts jpCounts = new ToolCounts();
        Map<Kind, Integer> totals = new EnumMap<>(Kind.class);
        for (Kind k : Kind.values()) totals.put(k, 0);

        // Compute totals and per-tool counts from the union of ids (per kind)
        Set<String> allIds = new HashSet<>();
        allIds.addAll(spoonMap.keySet());
        allIds.addAll(jpMap.keySet());

        Agreement agreement = new Agreement();

        for (String id : allIds) {
            Kind kind = Kind.valueOf(id.substring(id.lastIndexOf(':') + 1));
            boolean s = spoonMap.getOrDefault(id, false);
            boolean j = jpMap.getOrDefault(id, false);

            // increment totals per kind only once per occurrence id
            totals.put(kind, totals.get(kind) + 1);

            spoonCounts.add(kind, s);
            jpCounts.add(kind, j);
            agreement.add(kind, s, j);
        }

        // Prepare per-project summary JSON
        Map<String,Object> summary = new LinkedHashMap<>();
        summary.put("project", cfg.name);
        summary.put("javaVersion", 11);
        summary.put("classpath", !classpath.isEmpty());

        Map<String,Object> totalsMap = new LinkedHashMap<>();
        for (Kind k : Kind.values()) totalsMap.put(k.name(), totals.get(k));
        summary.put("totals", totalsMap);

        summary.put("spoon", toMap(spoonCounts));
        summary.put("javaparser", toMap(jpCounts));
        summary.put("agreement", toAgreementMap(agreement));

        // Write outputs under src/test/resources/results/<project>/
        Path outDir = resultsRoot.resolve(cfg.name);
        Files.createDirectories(outDir);

        // JSON summary
        JsonIO.writeJson(outDir.resolve(cfg.name + ".summary.json"), summary);

        // Logs
        if (!sp.unresolvedDiagnostics.isEmpty())
            Files.write(outDir.resolve(cfg.name + "-spoon.txt"), String.join(System.lineSeparator(), sp.unresolvedDiagnostics).getBytes());
        if (!jp.unresolvedDiagnostics.isEmpty())
            Files.write(outDir.resolve(cfg.name + "-javaparser.txt"), String.join(System.lineSeparator(), jp.unresolvedDiagnostics).getBytes());

        return summary;
    }

    public Map<String, Object> runOne(ProjectConfig cfg) throws Exception {
        System.out.println("current project:::"+cfg.name);
        Path projectDir = repoRoot.resolve(cfg.projectDir).normalize();

        List<Path> classpath = (cfg.classpathJars == null ? List.<String>of() : cfg.classpathJars)
                .stream().map(projectDir::resolve).collect(Collectors.toList());

        // Analyze with Spoon
        SpoonAnalyzer.Result sp = new SpoonAnalyzer().runProject(projectDir, cfg.sourceRoots, classpath);
        // Analyze with JavaParser
        JavaParserAnalyzer.Result jp = new JavaParserAnalyzer().runProject(projectDir, cfg.sourceRoots, classpath);

        // Build maps: occurrenceId -> resolved?
        Map<String, Boolean> spoonMap = new HashMap<>();
        for (Occurrence o : sp.occurrences) spoonMap.put(o.occurrenceId, o.resolved);
        Map<String, Boolean> jpMap = new HashMap<>();
        for (Occurrence o : jp.occurrences) jpMap.put(o.occurrenceId, o.resolved);

        // Diagnostics maps (occurrenceId -> diagnostic text)
        Map<String, String> spoonDiag = new HashMap<>();
        for (Occurrence o : sp.occurrences) if (o.diagnostic != null) spoonDiag.put(o.occurrenceId, o.diagnostic);
        Map<String, String> jpDiag = new HashMap<>();
        for (Occurrence o : jp.occurrences) if (o.diagnostic != null) jpDiag.put(o.occurrenceId, o.diagnostic);

        // Counters
        ToolCounts spoonCounts = new ToolCounts();
        ToolCounts jpCounts = new ToolCounts();
        Map<Kind, Integer> totals = new EnumMap<>(Kind.class);
        for (Kind k : Kind.values()) totals.put(k, 0);

        // Union of all occurrence ids
        Set<String> allIds = new HashSet<>();
        allIds.addAll(spoonMap.keySet());
        allIds.addAll(jpMap.keySet());

        Agreement agreement = new Agreement();

        for (String id : allIds) {
            Kind kind = Kind.valueOf(id.substring(id.lastIndexOf(':') + 1));
            boolean s = spoonMap.getOrDefault(id, false);
            boolean j = jpMap.getOrDefault(id, false);

            totals.put(kind, totals.get(kind) + 1);

            spoonCounts.add(kind, s);
            jpCounts.add(kind, j);
            agreement.add(kind, s, j);
        }

        // Prepare per-project summary JSON
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("project", cfg.name);
        summary.put("javaVersion", 11);
        summary.put("classpath", !classpath.isEmpty());

        Map<String, Object> totalsMap = new LinkedHashMap<>();
        for (Kind k : Kind.values()) totalsMap.put(k.name(), totals.get(k));
        summary.put("totals", totalsMap);

        summary.put("spoon", toMap(spoonCounts));
        summary.put("javaparser", toMap(jpCounts));
        summary.put("agreement", toAgreementMap(agreement));

        // Write outputs under src/test/resources/results/<project>/
        Path outDir = resultsRoot.resolve(cfg.name);
        Files.createDirectories(outDir);

        // JSON summary
        JsonIO.writeJson(outDir.resolve(cfg.name + ".summary.json"), summary);

        // Per-tool unresolved logs
        if (!sp.unresolvedDiagnostics.isEmpty()) {
            Files.writeString(outDir.resolve(cfg.name + "-spoon.txt"),
                    String.join(System.lineSeparator(), sp.unresolvedDiagnostics));
        }
        if (!jp.unresolvedDiagnostics.isEmpty()) {
            Files.writeString(outDir.resolve(cfg.name + "-javaparser.txt"),
                    String.join(System.lineSeparator(), jp.unresolvedDiagnostics));
        }

        // === Side-by-side compare log: ONLY when BOTH tools are UNRESOLVED ===
        StringBuilder compare = new StringBuilder();

        // Sort for stable output
        List<String> sortedIds = new ArrayList<>(allIds);
        Collections.sort(sortedIds);

        for (String id : sortedIds) {
            // id format: "<relPath>:<line>:<col>:<KIND>"
            int lastColon = id.lastIndexOf(':'); // before KIND
            String loc = id.substring(0, lastColon); // relPath:line:col

            boolean s = spoonMap.getOrDefault(id, false);
            boolean j = jpMap.getOrDefault(id, false);

            // ONLY include when BOTH are unresolved
            if (s || j) continue;

            String sMsg = Optional.ofNullable(spoonDiag.get(id)).orElse("").trim();
            String jMsg = Optional.ofNullable(jpDiag.get(id)).orElse("").trim();
            if (sMsg.isEmpty()) sMsg = "<no message>";
            if (jMsg.isEmpty()) jMsg = "<no message>";

            compare.append(loc).append('\n')
                    .append("  Spoon     : UNRESOLVED  — ").append(sMsg).append('\n')
                    .append("  JavaParser: UNRESOLVED  — ").append(jMsg).append('\n')
                    .append('\n');
        }

        Files.writeString(outDir.resolve(cfg.name + "-compare.txt"), compare.toString());

        return summary;
    }





    public void runAll(Path projectsJson) throws Exception {
        var cfgs = JsonIO.MAPPER.readValue(projectsJson.toFile(), new TypeReference<List<ProjectConfig>>() {});
        List<Map<String,Object>> summaries = new ArrayList<>();
        for (ProjectConfig cfg : cfgs) {
            System.out.println("[RQ1] Running project: " + cfg.name);
            summaries.add(runOne(cfg));
        }
        Path combined = resultsRoot.resolve("_combined/summary.json");
        JsonIO.writeJson(combined, Map.of("projects", summaries));
        System.out.println("[RQ1] Done. Combined summary: " + resourcesRoot.relativize(combined));
    }

    private static Map<String,Object> toMap(ToolCounts c){
        Map<String,Object> m = new LinkedHashMap<>();
        for (Kind k : Kind.values()) {
            int[] v = c.counts.get(k);
            m.put(k.name(), Map.of("resolved", v[0], "unresolved", v[1]));
        }
        return m;
    }
    private static Map<String,Object> toAgreementMap(Agreement a){
        Map<String,Object> m = new LinkedHashMap<>();
        for (Kind k : Kind.values()) {
            int[] b = a.buckets.get(k);
            m.put(k.name(), Map.of(
                    "bothResolved", b[0],
                    "bothUnresolved", b[1],
                    "spoonOnly", b[2],
                    "javaparserOnly", b[3]
            ));
        }
        return m;
    }
}
