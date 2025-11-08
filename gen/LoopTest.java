import unknown.*;

public class LoopTest {

    @TargetMethod
    public void printEvenNumbers(int limit) {
        for (int i = 0; i <= limit; i++) {
            if (i % 2 == 0) {
                System.out.println(i);
            }
        }
    }

    public LoopTest() {
    }
}
