package test.rq1;

import org.benchmark.rq1.ProjectRunner;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.nio.file.Paths;

public class RQ1BatchRunnerTest {
    @Test
    public void runAllProjects() throws Exception {
        Path repoRoot = Paths.get(System.getProperty("user.dir"));
        Path projectsJson = repoRoot.resolve("src/test/resources/config/projects.json");
        new ProjectRunner(repoRoot).runAll(projectsJson);
        // After this, check: src/test/resources/results/<project>/*.summary.json and logs
    }
}
