// Exercise 1: Thread and Runnable, start() vs run(), join(), thread names,
// and the main thread. The output is deterministic: every line that another
// thread prints happens before main prints anything after join().
public class Ex1ThreadBasics {
    public static void main(String[] args) throws InterruptedException {
        Thread current = Thread.currentThread();
        System.out.println("main runs on: " + current.getName());

        // A Runnable is a functional interface (lesson 15): void run().
        Runnable task = () ->
                System.out.println("  task runs on: " + Thread.currentThread().getName());

        Thread worker = new Thread(task, "worker-1");
        System.out.println("before start: state " + worker.getState());

        // run() is an ordinary method call: no new thread, runs on main.
        System.out.println("worker.run():");
        worker.run();

        // start() asks the JVM to create a new thread, which then calls run().
        System.out.println("worker.start() + join():");
        worker.start();
        worker.join();                       // main waits until worker has finished
        System.out.println("after join: state " + worker.getState());

        // A thread can only be started once.
        try {
            worker.start();
        } catch (IllegalThreadStateException e) {
            System.out.println("second start() -> " + e);
        }

        // Thread.ofPlatform() is the builder style (Java 21+).
        Thread built = Thread.ofPlatform().name("builder-made").unstarted(task);
        built.start();
        built.join();

        // Three threads that each compute a result into their own array slot.
        int[] squares = new int[3];
        Thread[] threads = new Thread[3];
        for (int i = 0; i < 3; i++) {
            int n = i + 1;                   // effectively final copy for the lambda
            threads[i] = new Thread(() -> squares[n - 1] = n * n, "sq-" + n);
            threads[i].start();
        }
        for (Thread t : threads) {
            t.join();                        // wait for all three
        }
        System.out.println("squares after join: " + java.util.Arrays.toString(squares));
    }
}
