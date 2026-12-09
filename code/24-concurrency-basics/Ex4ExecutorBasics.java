// Exercise 4: a fixed thread pool, submit(Callable) -> Future, get(),
// invokeAll, and try-with-resources closing the pool. Results are read in
// submission order, so the output is deterministic.
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Ex4ExecutorBasics {
    // A "slow" computation: sum of 1..n.
    static long sumTo(int n) {
        long sum = 0;
        for (int i = 1; i <= n; i++) {
            sum += i;
        }
        return sum;
    }

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        try (ExecutorService pool = Executors.newFixedThreadPool(3)) {
            // submit a Callable: a task that returns a value
            Callable<Long> job = () -> sumTo(1_000);
            Future<Long> future = pool.submit(job);
            Long result = future.get();          // blocks until the task has finished
            System.out.println("get() = " + result + ", isDone = " + future.isDone());

            // several tasks: keep the Futures in a list, read them in order
            List<Future<Long>> futures = new ArrayList<>();
            for (int n : new int[] {10, 100, 1_000_000}) {
                futures.add(pool.submit(() -> sumTo(n)));
            }
            for (Future<Long> f : futures) {
                System.out.println("future -> " + f.get());
            }

            // invokeAll: submit a whole list, wait for all, Futures in list order
            List<Callable<String>> words = List.of(
                    () -> "alpha".toUpperCase(),
                    () -> "beta".toUpperCase(),
                    () -> "gamma".toUpperCase());
            List<Future<String>> done = pool.invokeAll(words);
            List<String> upper = new ArrayList<>();
            for (Future<String> f : done) {
                upper.add(f.get());              // all are already done: no waiting
            }
            System.out.println("invokeAll -> " + upper);
        } // close(): no new tasks, waits for running ones, then the threads end
        System.out.println("pool closed");
    }
}
