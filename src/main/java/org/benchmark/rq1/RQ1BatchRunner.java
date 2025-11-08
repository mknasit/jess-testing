package org.benchmark.rq1;

import java.nio.file.Path;
import java.nio.file.Paths;

public final class RQ1BatchRunner {
    public static void main(String[] args) throws Exception {
        Path repoRoot = Paths.get(System.getProperty("user.dir"));
        Path projectsJson = repoRoot.resolve("src/test/resources/config/projects.json");
        new ProjectRunner(repoRoot).runAll(projectsJson);
    }
}
