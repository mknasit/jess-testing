package test.jess.packagefinder;

import org.benchmark.BenchmarkRunner;
import org.junit.jupiter.api.Test;

public class packFinderTest {
    @Test
    public void dependencyTest() throws InterruptedException {
        String filePath = "/Users/mitul/Documents/study/Thesis/partial compilation/JessTesting/src/test/resources/jess/packagefinder/Class1.java";
        BenchmarkRunner.runBenchmark(filePath, null, null);
    }

}
