// Exercise 3: an array variable holds a REFERENCE to an array object.
// Copying the variable copies the reference (aliasing), and a method that
// receives an array can change its contents.
import java.util.Arrays;

public class Ex3References {
    public static void main(String[] args) {
        int[] a = {1, 2, 3};
        int[] b = a;                   // alias: same array
        b[1] = 42;
        System.out.println("a = " + Arrays.toString(a) + ", b = " + Arrays.toString(b));

        doubleAll(a);
        System.out.println("after doubleAll(a): " + Arrays.toString(a));

        replace(a);
        System.out.println("after replace(a):   " + Arrays.toString(a));

        int x = 5;
        addOne(x);
        System.out.println("after addOne(x):    x = " + x);

        int[] p = {1, 2, 3};
        int[] q = {1, 2, 3};
        System.out.println("p == q              -> " + (p == q));
        System.out.println("p.equals(q)         -> " + p.equals(q));
        System.out.println("Arrays.equals(p, q) -> " + Arrays.equals(p, q));
    }

    // The method gets a copy of the reference, which points to the caller's array
    static void doubleAll(int[] arr) {
        for (int i = 0; i < arr.length; i++) {
            arr[i] *= 2;
        }
    }

    // Re-pointing the parameter only changes the method's own copy of the reference
    static void replace(int[] arr) {
        arr = new int[] {0, 0, 0};
        arr[0] = 7;
    }

    // A primitive parameter is a copy of the value
    static void addOne(int n) {
        n++;
    }
}
