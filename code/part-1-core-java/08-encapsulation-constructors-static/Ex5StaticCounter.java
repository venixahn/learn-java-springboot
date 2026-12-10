// Exercise 5: a static field exists once per class; an instance field exists
// once per object. A static method has no "this", so it can't see instance fields.
//
// Broken version (inside Ticket.describeAll):
//     return "number " + number;
// javac says:
//     Ex5StaticCounter.java:31: error: non-static variable number cannot be referenced from a static context
//             return "number " + number;
//                                ^
//     1 error
// and with this.number instead:
//     Ex5StaticCounter.java:31: error: non-static variable this cannot be referenced from a static context
//             return "number " + this.number;
//                                ^
//     1 error
class Ticket {
    static int issued = 0;      // shared: one variable for the whole class
    int number;                 // per object: every ticket has its own
    int visits = 0;             // per object

    Ticket() {
        issued++;
        number = issued;
    }

    void use() {
        visits++;               // instance method: can use instance AND static fields
    }

    static String describeAll() {
        return "tickets issued: " + issued;   // fixed: static method uses only static data
    }
}

public class Ex5StaticCounter {
    public static void main(String[] args) {
        System.out.println(Ticket.describeAll());
        Ticket a = new Ticket();
        Ticket b = new Ticket();
        Ticket c = new Ticket();
        a.use();
        a.use();
        b.use();
        System.out.println("a: number " + a.number + ", visits " + a.visits);
        System.out.println("b: number " + b.number + ", visits " + b.visits);
        System.out.println("c: number " + c.number + ", visits " + c.visits);
        System.out.println(Ticket.describeAll());

        Ticket.issued = 100;                       // one change, seen through every object
        System.out.println("a.issued = " + a.issued + ", c.issued = " + c.issued);   // legal but misleading; javac -Xlint warns
    }
}
