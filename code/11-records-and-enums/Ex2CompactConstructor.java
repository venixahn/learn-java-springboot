// Exercise 2: a compact constructor (no parameter list) runs before the
// fields are assigned. It can check the arguments and throw, or replace a
// parameter with a cleaned-up value; Java assigns the fields at the end.
//
// Broken version (inside the compact constructor of Ex2Range):
//     this.low = low;
// javac says:
//     Ex2CompactConstructor.java:17: error: cannot assign a value to final variable low
//             this.low = low;
//                 ^
//     1 error
record Ex2Range(int low, int high) {
    Ex2Range {                                   // compact: no (int low, int high)
        if (low > high) {
            throw new IllegalArgumentException("low " + low + " > high " + high);
        }
        // fixed: no assignments here; Java adds  this.low = low; this.high = high;
    }

    int length() {
        return high - low;
    }
}

record Ex2Username(String name) {
    Ex2Username {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        name = name.strip().toLowerCase();       // reassign the parameter, not the field
    }
}

public class Ex2CompactConstructor {
    public static void main(String[] args) {
        Ex2Range r = new Ex2Range(10, 25);
        System.out.println(r + ", length " + r.length());

        try {
            new Ex2Range(9, 1);
        } catch (IllegalArgumentException e) {
            System.out.println("new Ex2Range(9, 1) -> " + e);
        }

        Ex2Username u = new Ex2Username("  Ada  ");
        System.out.println(u + ", equals new Ex2Username(\"ADA\"): "
                + u.equals(new Ex2Username("ADA")));

        try {
            new Ex2Username("   ");
        } catch (IllegalArgumentException e) {
            System.out.println("new Ex2Username(\"   \") -> " + e.getMessage());
        }
    }
}
