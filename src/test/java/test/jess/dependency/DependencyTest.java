package test.jess.dependency;

import org.benchmark.BenchmarkRunner;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DependencyTest {
    @Test
    public void dependencyTest() throws InterruptedException {
        String filePath = "/Users/mitul/Documents/study/Thesis/partial compilation/JessTesting/src/test/resources/jess/dependency/jar1/src/main/java/Test.java";
        BenchmarkRunner.runBenchmark(filePath, null,null);
    }

}
