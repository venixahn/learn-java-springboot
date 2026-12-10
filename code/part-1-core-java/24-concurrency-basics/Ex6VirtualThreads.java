// Exercise 6: virtual threads. The counts are deterministic; the elapsed
// time is printed only as a rough idea and VARIES by machine and run.
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Ex6VirtualThreads {
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        // Two ways to start a single virtual thread.
        Thread v1 = Thread.ofVirtual().name("virtual-1").start(
                () -> System.out.println("hello from " + Thread.currentThread().getName()));
        v1.join();

        Thread v2 = Thread.startVirtualThread(() -> { });
        v2.join();
        System.out.println("v2 name is empty: " + v2.getName().isEmpty()
                + ", isVirtual: " + v2.isVirtual());
        System.out.println("main isVirtual: " + Thread.currentThread().isVirtual());

        // 10_000 tasks that each "wait for I/O" for 100 ms.
        int tasks = 10_000;
        long start = System.nanoTime();
        List<Future<Integer>> futures = new ArrayList<>();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < tasks; i++) {
                int id = i;
                futures.add(executor.submit(() -> {
                    Thread.sleep(Duration.ofMillis(100));   // blocking call: the virtual
                    return id % 2;                          // thread is parked, not a carrier
                }));
            }
        } // close() waits for all 10_000
        long ms = (System.nanoTime() - start) / 1_000_000;

        int odd = 0;
        for (Future<Integer> f : futures) {
            odd += f.get();
        }
        System.out.println("tasks finished: " + futures.size() + ", odd ids: " + odd);
        System.out.println("elapsed: about " + ms + " ms (varies)");
    }
}
