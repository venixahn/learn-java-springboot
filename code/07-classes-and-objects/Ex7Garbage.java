// Exercise 7: an object that no variable can reach any more is garbage, and
// the garbage collector frees its memory. This loop creates far more data in
// total than the heap can hold, but only one object is reachable at a time.
class Blob {
    int id;
    int[] data;      // 1,000 ints: about 4 KB per Blob
}

public class Ex7Garbage {
    public static void main(String[] args) {
        long maxMb = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        System.out.println("max heap: about " + maxMb + " MB");

        Blob current = null;
        int count = 200_000;
        for (int i = 0; i < count; i++) {
            Blob b = new Blob();
            b.id = i;
            b.data = new int[1000];
            current = b;   // the previous Blob is now unreachable
        }
        long totalMb = (long) count * 1000 * 4 / (1024 * 1024);
        System.out.println("created " + count + " blobs, about " + totalMb + " MB of int data in total");
        System.out.println("still reachable: blob " + current.id);

        // Keeping every Blob in an array would keep them all reachable:
        //     Blob[] all = new Blob[count];  ...  all[i] = b;
        // With a 32 MB heap that throws java.lang.OutOfMemoryError: Java heap space
    }
}
