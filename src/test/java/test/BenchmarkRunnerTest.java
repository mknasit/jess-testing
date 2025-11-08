package test;

import org.benchmark.BenchmarkRunner;
import org.junit.jupiter.api.Test;

import java.util.List;


public class BenchmarkRunnerTest {


    @Test
    public void test1() throws InterruptedException {
        List<String> packageRoots = List.of("/Users/mitul/Documents/study/Thesis/partial compilation/JessTesting/src/test/resources/classes/input");  // this is key
        List<String> jars = List.of("/Users/mitul/Documents/study/Thesis/partial compilation/JessTesting/src/test/resources/classes/jars/test1.jar");
        String filePath = "/Users/mitul/Documents/study/Thesis/partial compilation/JessTesting/src/test/resources/classes/input/MainTest.java";
        BenchmarkRunner.runBenchmark(filePath, packageRoots,jars);
    }

    @Test
    public void test2() throws InterruptedException {
        List<String> packageRoots = List.of("/Users/mitul/Documents/study/Thesis/partial compilation/JessTesting/src/test/resources/classes/lib");  // this is key
        List<String> jars = List.of("/Users/mitul/Documents/study/Thesis/partial compilation/JessTesting/src/test/resources/classes/jars/lib.jar");
        String filePath = "/Users/mitul/Documents/study/Thesis/partial compilation/JessTesting/src/test/resources/classes/testscenario/test2.java";
        BenchmarkRunner.runBenchmark(filePath, packageRoots,null);
    }

    @Test
    public void Unresolved() throws InterruptedException {
        String filePath = "/Users/mitul/Documents/study/Thesis/partial compilation/JessTesting/src/test/resources/classes/test1.java";
        BenchmarkRunner.runBenchmark(filePath,null,null);
    }
}
