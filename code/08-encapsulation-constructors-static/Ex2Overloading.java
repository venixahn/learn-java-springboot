// Exercise 2: overloaded constructors that chain with this(...), so the real
// work (and the validation) lives in exactly one constructor.
class Pizza {
    private final String size;
    private final int slices;
    private final boolean extraCheese;

    Pizza() {
        this("medium");                        // -> Pizza(String)
        System.out.println("  Pizza() body");
    }

    Pizza(String size) {
        this(size, false);                     // -> Pizza(String, boolean)
        System.out.println("  Pizza(String) body");
    }

    Pizza(String size, boolean extraCheese) {  // the "main" constructor
        System.out.println("  Pizza(String, boolean) body");
        this.slices = switch (size) {
            case "small" -> 4;
            case "medium" -> 8;
            case "large" -> 12;
            default -> throw new IllegalArgumentException("unknown size: " + size);
        };
        this.size = size;
        this.extraCheese = extraCheese;
    }

    @Override
    public String toString() {
        return size + " pizza, " + slices + " slices" + (extraCheese ? ", extra cheese" : "");
    }
}

public class Ex2Overloading {
    public static void main(String[] args) {
        System.out.println("new Pizza():");
        Pizza p1 = new Pizza();
        System.out.println("-> " + p1);

        System.out.println("new Pizza(\"large\", true):");
        Pizza p2 = new Pizza("large", true);
        System.out.println("-> " + p2);

        try {
            new Pizza("huge");
        } catch (IllegalArgumentException e) {
            System.out.println("new Pizza(\"huge\") -> " + e);
        }
    }
}
