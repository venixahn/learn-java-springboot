// Exercise 1: one class, two objects. Each object has its own fields,
// and an instance method works on the object it is called on.
class Lamp {
    String room;     // fields (state)
    boolean on;
    int switches;

    void toggle() {  // instance method (behaviour): no static
        on = !on;
        switches++;
    }

    void describe() {
        System.out.println(room + " lamp is " + (on ? "on" : "off") + " (switches: " + switches + ")");
    }
}

public class Ex1FirstClass {
    public static void main(String[] args) {
        Lamp kitchen = new Lamp();
        Lamp desk = new Lamp();
        kitchen.room = "Kitchen";
        desk.room = "Desk";

        kitchen.toggle();
        kitchen.toggle();
        kitchen.toggle();
        desk.toggle();

        kitchen.describe();
        desk.describe();
        System.out.println("kitchen.switches + desk.switches = " + (kitchen.switches + desk.switches));

        // Broken version, calling an instance method on the class instead of an object:
        //     Lamp.toggle();
        // javac says:
        //     Ex1FirstClass.java:42: error: non-static method toggle() cannot be referenced from a static context
        //             Lamp.toggle();
        //                 ^
        //     1 error
        // Fixed: call it on an object.
        desk.toggle();
        desk.describe();
    }
}
