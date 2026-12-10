// Exercise 3: private fields can only be touched inside their own class.
// A setter that validates keeps the object valid; a field with no setter
// can't be changed from outside at all.
//
// Broken version (in main):
//     t.celsius = -10;
// javac says:
//     Ex3PrivateAccess.java:48: error: celsius has private access in Thermostat
//             t.celsius = -10;
//              ^
//     1 error
class Thermostat {
    private static final double ABSOLUTE_ZERO = -273.15;

    private double celsius;
    private final String location;   // no setter: read-only from outside

    Thermostat(String location, double celsius) {
        this.location = location;
        setCelsius(celsius);             // reuse the setter's check
    }

    public double getCelsius() {
        return celsius;
    }

    public double getFahrenheit() {      // a "getter" for a value that isn't stored
        return celsius * 9 / 5 + 32;
    }

    public String getLocation() {
        return location;
    }

    public void setCelsius(double celsius) {
        if (celsius < ABSOLUTE_ZERO) {
            throw new IllegalArgumentException("below absolute zero: " + celsius);
        }
        this.celsius = celsius;
    }
}

public class Ex3PrivateAccess {
    public static void main(String[] args) {
        Thermostat t = new Thermostat("kitchen", 21.5);
        System.out.println(t.getLocation() + ": " + t.getCelsius() + " C = " + t.getFahrenheit() + " F");

        t.setCelsius(-10);                   // fixed: go through the setter
        System.out.println(t.getLocation() + ": " + t.getCelsius() + " C = " + t.getFahrenheit() + " F");

        try {
            t.setCelsius(-500);
        } catch (IllegalArgumentException e) {
            System.out.println("setCelsius(-500) -> " + e.getMessage());
        }
        System.out.println("still " + t.getCelsius() + " C");
    }
}
