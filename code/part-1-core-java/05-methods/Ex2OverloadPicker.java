// Exercise 2: which overload does the compiler pick?
//
// It looks at the argument types at compile time:
//   1. an exact match, or one reached by widening (byte -> int -> long -> double),
//      choosing the most specific (closest) one;
//   2. (then matches that need wrapper types like Integer, covered later);
//   3. only if nothing else fits: a varargs method.
//
// A call where two methods fit equally well doesn't compile:
//     static void pair(int a, long b)
//     static void pair(long a, int b)
//     pair(1, 2);
// javac says:
//     Ex2OverloadPicker.java:32: error: reference to pair is ambiguous
//             pair(1, 2);
//             ^
//       both method pair(int,long) in Ex2OverloadPicker and method pair(long,int) in Ex2OverloadPicker match
//     1 error
public class Ex2OverloadPicker {
    public static void main(String[] args) {
        byte small = 3;
        float f = 1.5f;

        show(5);           // exact: int
        show(5L);          // exact: long
        show(small);       // byte widens; int is the closest fit
        show('A');         // char widens to int
        show(f);           // float widens to double
        show("hi");        // exact: String
        show();            // nothing else fits zero arguments: varargs
        show(1, 2, 3);     // nothing else fits three arguments: varargs
        pair(1, 2L);       // fixed call: the L makes it unambiguous
    }

    static void show(int x)     { System.out.println("show(int)     <- " + x); }
    static void show(long x)    { System.out.println("show(long)    <- " + x); }
    static void show(double x)  { System.out.println("show(double)  <- " + x); }
    static void show(String x)  { System.out.println("show(String)  <- " + x); }
    static void show(int... xs) { System.out.println("show(int...)  <- " + xs.length + " value(s)"); }

    static void pair(int a, long b) { System.out.println("pair(int, long)"); }
    static void pair(long a, int b) { System.out.println("pair(long, int)"); }
}
