// Exercise 6: == compares references (same object?), .equals() compares text.
//
// String literals with the same text share ONE object from the string pool,
// so == happens to be true for them. Strings created at runtime are new objects.
public class Ex6StringEquality {
    public static void main(String[] args) {
        String a = "hi";                  // from the pool
        String b = "hi";                  // same pooled object as a
        String c = new String("hi");      // a brand-new object on the heap
        String part = "h";
        String d = part + "i";            // built at runtime: a new object
        String e = "h" + "i";             // two literals: joined at compile time, pooled

        System.out.println("a == b          -> " + (a == b));
        System.out.println("a == c          -> " + (a == c));
        System.out.println("a.equals(c)     -> " + a.equals(c));
        System.out.println("a == d          -> " + (a == d));
        System.out.println("a.equals(d)     -> " + a.equals(d));
        System.out.println("a == e          -> " + (a == e));
        System.out.println("a == d.intern() -> " + (a == d.intern()));
        System.out.println("\"HI\".equalsIgnoreCase(a) -> " + "HI".equalsIgnoreCase(a));
    }
}
