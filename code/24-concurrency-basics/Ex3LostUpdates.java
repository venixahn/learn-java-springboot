// Exercise 3: a race condition on count++ and three fixes.
// The "unsafe" total VARIES from run to run; the three fixed totals are
// always 200000.
import java.util.concurrent.atomic.AtomicInteger;

public class Ex3LostUpdates {
    static final int PER_THREAD = 100_000;

    static int unsafeCount = 0;

    static int methodCount = 0;
    static synchronized void incrementMethod() {     // locks Ex3LostUpdates.class
        methodCount++;
    }

    static int blockCount = 0;
    static final Object LOCK = new Object();

    static final AtomicInteger atomicCount = new AtomicInteger();

    // Runs the same task on two threads and waits for both.
    static void runTwice(Runnable task) throws InterruptedException {
        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);
        t1.start();
        t2.start();
        t1.join();
        t2.join();
    }

    public static void main(String[] args) throws InterruptedException {
        runTwice(() -> {
            for (int i = 0; i < PER_THREAD; i++) {
                unsafeCount++;                        // read, add 1, write: not atomic
            }
        });
        System.out.println("expected            " + 2 * PER_THREAD);
        System.out.println("unsafe count++      " + unsafeCount);

        runTwice(() -> {
            for (int i = 0; i < PER_THREAD; i++) {
                incrementMethod();
            }
        });
        System.out.println("synchronized method " + methodCount);

        runTwice(() -> {
            for (int i = 0; i < PER_THREAD; i++) {
                synchronized (LOCK) {                 // only one thread at a time in here
                    blockCount++;
                }
            }
        });
        System.out.println("synchronized block  " + blockCount);

        runTwice(() -> {
            for (int i = 0; i < PER_THREAD; i++) {
                atomicCount.incrementAndGet();        // one atomic read-modify-write
            }
        });
        System.out.println("AtomicInteger       " + atomicCount.get());
    }
}
