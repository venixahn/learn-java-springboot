// Exercise 2: a variable holds a reference. Copying it makes an alias, and a
// method gets a copy of the reference: it can change the object's fields,
// but it can't make the caller's variable point somewhere else.
class Counter {
    int value;

    void increment() {
        value++;
    }
}

public class Ex2References {
    public static void main(String[] args) {
        Counter a = new Counter();
        Counter b = a;              // alias: one object, two arrows
        b.increment();
        b.increment();
        System.out.println("a.value = " + a.value + ", b.value = " + b.value + ", a == b: " + (a == b));

        bump(a);
        System.out.println("after bump(a):    a.value = " + a.value);

        replace(a);
        System.out.println("after replace(a): a.value = " + a.value);

        a = new Counter();          // a now points to a brand-new object
        System.out.println("after a = new Counter(): a.value = " + a.value + ", b.value = " + b.value + ", a == b: " + (a == b));

        Counter c = fresh(42);      // a method can create an object and return the reference
        System.out.println("fresh(42).value = " + c.value);
    }

    // Changes the object the caller's variable points to
    static void bump(Counter c) {
        c.value += 10;
    }

    // Re-points only the method's own copy of the reference
    static void replace(Counter c) {
        c = new Counter();
        c.value = 999;
    }

    static Counter fresh(int start) {
        Counter c = new Counter();
        c.value = start;
        return c;
    }
}
