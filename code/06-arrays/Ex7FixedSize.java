// Exercise 7: an array's length is fixed when it's created.
// "Growing" one means creating a bigger array and copying the old values over.
//
// Broken version:
//     int[] data = {1, 2, 3};
//     data.length = 4;
// javac says:
//     Ex7FixedSize.java:17: error: cannot assign a value to final variable length
//             data.length = 4;
//                 ^
//     1 error
import java.util.Arrays;

public class Ex7FixedSize {
    public static void main(String[] args) {
        int[] data = {1, 2, 3};
        data = Arrays.copyOf(data, data.length + 1);   // fixed: make a new, longer array
        data[3] = 4;
        System.out.println("grown: " + Arrays.toString(data));

        // Adding many values: double the capacity whenever it's full
        int[] buffer = new int[2];
        int size = 0;
        for (int v = 10; v <= 70; v += 10) {
            if (size == buffer.length) {
                buffer = Arrays.copyOf(buffer, buffer.length * 2);
                System.out.println("  grew to capacity " + buffer.length);
            }
            buffer[size++] = v;
        }
        System.out.println("size " + size + ", capacity " + buffer.length);
        System.out.println("used part: " + Arrays.toString(Arrays.copyOf(buffer, size)));
        System.out.println("whole buffer: " + Arrays.toString(buffer));
    }
}
