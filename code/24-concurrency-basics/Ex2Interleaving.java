// Exercise 2: two threads printing at the same time. The ORDER of the lines
// is NOT deterministic: it changes from run to run. The short sleep only makes
// the interleaving easy to see; it does not control the order.
public class Ex2Interleaving {
    static void count(String who) {
        for (int i = 1; i <= 4; i++) {
            System.out.println(who + " " + i);
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Thread a = new Thread(() -> count("A"));
        Thread b = new Thread(() -> count("B"));
        a.start();
        b.start();
        a.join();
        b.join();
        System.out.println("both done");    // always last: main joined both
    }
}
