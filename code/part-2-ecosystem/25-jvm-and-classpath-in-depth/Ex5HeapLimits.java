// Exercise 5: the heap has a maximum size (-Xmx). Objects that are still
// reachable can't be freed, so a list that keeps growing fills the heap.
//   java -Xmx32m -cp out Ex5HeapLimits          catches the error and reports
//   java -Xmx32m -cp out Ex5HeapLimits crash    lets the error escape
import java.util.ArrayList;
import java.util.List;

public class Ex5HeapLimits {
    static final long MB = 1024 * 1024;
    static final int CHUNK = 256 * 1024;       // 256 KB per array

    static void printMemory(String label) {
        Runtime rt = Runtime.getRuntime();
        System.out.printf("%-12s max %4d MB, total %3d MB, free %3d MB%n", label,
                rt.maxMemory() / MB, rt.totalMemory() / MB, rt.freeMemory() / MB);
    }

    static void fill(List<byte[]> keep) {
        while (true) {
            keep.add(new byte[CHUNK]);         // each array stays reachable through the list
        }
    }

    public static void main(String[] args) {
        printMemory("at start:");
        List<byte[]> keep = new ArrayList<>();
        if (args.length > 0 && args[0].equals("crash")) {
            fill(keep);                        // throws OutOfMemoryError
        }

        try {
            fill(keep);
        } catch (OutOfMemoryError e) {
            int held = keep.size();
            keep = null;   // drop the only reference FIRST: printing needs memory too
            System.out.println("caught " + e);
            System.out.println("256 KB arrays held when the heap was full: " + held
                    + " (about " + held / 4 + " MB)");
        }
        byte[] again = new byte[10 * 1024 * 1024];   // works: the GC reclaims the old arrays
        System.out.println("allocated " + again.length / MB + " MB more after dropping the list");
        printMemory("at the end:");
    }
}
