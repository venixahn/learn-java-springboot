// Exercise 6: garbage is memory the program can no longer reach. Dropping the
// last reference doesn't free anything by itself: the garbage collector does,
// when it runs. System.gc() only asks it to run.
//   java -cp out Ex6GarbageCollection
//   java -Xlog:gc -cp out Ex6GarbageCollection                  log every collection
//   java -XX:+UseSerialGC -cp out Ex6GarbageCollection          another collector
//   java -XX:+DisableExplicitGC -cp out Ex6GarbageCollection    System.gc() is ignored
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

public class Ex6GarbageCollection {
    static final long MB = 1024 * 1024;

    static long usedMb() {
        Runtime rt = Runtime.getRuntime();
        return (rt.totalMemory() - rt.freeMemory()) / MB;
    }

    public static void main(String[] args) {
        List<String> names = new ArrayList<>();
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            names.add(gc.getName());
        }
        System.out.println("collectors: " + names);

        // Short-lived garbage: each array is unreachable as soon as the loop moves on.
        long checksum = 0;
        for (int i = 0; i < 2_000; i++) {
            byte[] temp = new byte[100 * 1024];   // 2,000 x 100 KB, about 200 MB in total
            checksum += temp.length;
        }
        System.out.println("0. made about " + checksum / MB + " MB of short-lived garbage, used now about "
                + usedMb() + " MB");

        List<byte[]> data = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            data.add(new byte[100 * 1024]);   // 400 x 100 KB, about 40 MB
        }
        System.out.println("1. reachable through data:   used about " + usedMb() + " MB");

        data = null;                           // the list and its arrays are now unreachable
        System.out.println("2. after data = null:        used about " + usedMb() + " MB");

        System.gc();                           // a request, not a command
        System.out.println("3. after System.gc():        used about " + usedMb() + " MB");
    }
}
