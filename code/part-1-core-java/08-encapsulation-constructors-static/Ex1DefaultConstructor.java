// Exercise 1: a class with no constructor gets a free, empty "default
// constructor". As soon as you write any constructor, that free one is gone.
//
// Broken version (in main):
//     Lamp plain = new Lamp();
// javac says:
//     Ex1DefaultConstructor.java:32: error: constructor Lamp in class Lamp cannot be applied to given types;
//             Lamp plain = new Lamp();
//                          ^
//       required: String
//       found:    no arguments
//       reason: actual and formal argument lists differ in length
//     1 error
class Bulb {
    int watts;          // no constructor written: Java adds  Bulb() { }
    boolean on;
}

class Lamp {
    String room;
    boolean on;

    Lamp(String room) { // writing this removes the default constructor
        this.room = room;
    }
}

public class Ex1DefaultConstructor {
    public static void main(String[] args) {
        Bulb b = new Bulb();                      // the default constructor
        System.out.println("Bulb: watts=" + b.watts + ", on=" + b.on);
        Lamp plain = new Lamp("hall");            // fixed: pass the room
        System.out.println("Lamp: room=" + plain.room + ", on=" + plain.on);
    }
}
