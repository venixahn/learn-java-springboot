// Exercise 5: an exception thrown inside a task comes back from get()
// wrapped in an ExecutionException. Also the pre-Java-19 way of shutting a
// pool down: shutdown() + awaitTermination().
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class Ex5ExecutorErrors {
    static int parse(String s) {
        return Integer.parseInt(s);              // throws NumberFormatException on "x"
    }

    public static void main(String[] args) throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Future<Integer> ignored;
        try {
            List<String> inputs = List.of("12", "x", "30");
            for (String in : inputs) {
                Future<Integer> f = pool.submit(() -> parse(in));
                try {
                    System.out.println(in + " -> " + f.get());
                } catch (ExecutionException e) {
                    System.out.println(in + " -> " + e);
                    System.out.println("     cause: " + e.getCause());
                }
            }

            // A task that fails and is never asked with get(): nothing is printed,
            // the exception just sits inside the Future.
            ignored = pool.submit(() -> parse("oops"));
        } finally {
            pool.shutdown();                     // stop accepting tasks
            boolean finished = pool.awaitTermination(5, TimeUnit.SECONDS);
            System.out.println("terminated: " + finished);
        }
        System.out.println("ignored future: state " + ignored.state()
                + ", " + ignored.exceptionNow());

        try {
            pool.submit(() -> 1);
        } catch (java.util.concurrent.RejectedExecutionException e) {
            System.out.println("submit after shutdown -> RejectedExecutionException");
        }
    }
}
