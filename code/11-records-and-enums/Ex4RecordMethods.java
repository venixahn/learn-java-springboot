// Exercise 4: a record body may add methods, static fields and static
// factory methods. It may not extend a class or add instance fields.
//
// Broken version 1 (extending a class):
//     record Ex4Temperature(double celsius) extends Number { ... }
// javac says:
//     Ex4RecordMethods.java:20: error: '{' expected
//     record Ex4Temperature(double celsius) extends Number {
//                                          ^
//     1 error
//
// Broken version 2 (an extra instance field in the body):
//     private int readings;
// javac says:
//     Ex4RecordMethods.java:22: error: field declaration must be static
//         private int readings;
//                     ^
//       (consider replacing field with record component)
//     1 error
record Ex4Temperature(double celsius) {
    static final double ABSOLUTE_ZERO = -273.15;   // static fields are allowed
    // fixed: no instance field here; all state lives in the components

    Ex4Temperature {
        if (celsius < ABSOLUTE_ZERO) {
            throw new IllegalArgumentException("below absolute zero: " + celsius);
        }
    }

    static Ex4Temperature ofFahrenheit(double f) {  // a static factory
        return new Ex4Temperature((f - 32) * 5 / 9);
    }

    double fahrenheit() {                           // a computed value, not stored
        return celsius * 9 / 5 + 32;
    }

    Ex4Temperature warmer(double by) {              // "changing" returns a new record
        return new Ex4Temperature(celsius + by);
    }

    boolean isFreezing() {
        return celsius <= 0;
    }
}

public class Ex4RecordMethods {
    public static void main(String[] args) {
        Ex4Temperature today = new Ex4Temperature(21.5);
        Ex4Temperature body = Ex4Temperature.ofFahrenheit(98.6);
        Ex4Temperature tomorrow = today.warmer(-25);

        System.out.println(today + " = " + today.fahrenheit() + " F");
        System.out.println(body);
        System.out.println(tomorrow + ", freezing: " + tomorrow.isFreezing());
        System.out.println("today unchanged: " + today);
    }
}
