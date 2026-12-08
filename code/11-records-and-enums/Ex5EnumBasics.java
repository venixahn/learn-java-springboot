// Exercise 5: an enum is a type with a fixed set of named instances.
// values(), valueOf(), name() and ordinal() come for free, == is the right
// way to compare, and a switch can use the constants as labels.
enum Ex5Level { LOW, MEDIUM, HIGH }

public class Ex5EnumBasics {
    static String advice(Ex5Level level) {
        return switch (level) {             // no default: all three constants are covered
            case LOW -> "relax";
            case MEDIUM -> "keep an eye on it";
            case HIGH -> "act now";
        };
    }

    public static void main(String[] args) {
        for (Ex5Level l : Ex5Level.values()) {
            System.out.println(l.ordinal() + " " + l.name() + " -> " + advice(l));
        }

        Ex5Level parsed = Ex5Level.valueOf("HIGH");
        System.out.println("valueOf(\"HIGH\") == HIGH -> " + (parsed == Ex5Level.HIGH));
        System.out.println("toString: " + parsed + ", compareTo(LOW): " + parsed.compareTo(Ex5Level.LOW));

        Ex5Level current = Ex5Level.MEDIUM;
        switch (current) {                  // a switch statement with arrow labels
            case LOW, MEDIUM -> System.out.println("no alarm for " + current);
            case HIGH -> System.out.println("alarm!");
        }

        try {
            Ex5Level.valueOf("high");       // names are case-sensitive
        } catch (IllegalArgumentException e) {
            System.out.println("valueOf(\"high\") -> " + e);
        }
    }
}
