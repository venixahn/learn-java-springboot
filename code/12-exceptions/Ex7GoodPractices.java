// Exercise 7: good habits.
// (a) Swallowing an exception hides a bug; the program goes on with a wrong value.
// (b) Failing fast: check arguments where they come in, not where they break.
// (c) An expected "no result" can be a return value; a broken rule is an exception.
class Ex7Recipe {
    private final String name;
    private final int servings;

    Ex7Recipe(String name, int servings) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (servings < 1) {
            throw new IllegalArgumentException("servings must be at least 1, was " + servings);
        }
        this.name = name;
        this.servings = servings;
    }

    String scaled(int grams, int forPeople) {
        return name + ": " + (grams * forPeople / servings) + " g for " + forPeople;
    }
}

class Ex7LazyRecipe {                                   // no checks at all
    private final String name;
    private final int servings;

    Ex7LazyRecipe(String name, int servings) {
        this.name = name;
        this.servings = servings;
    }

    String scaled(int grams, int forPeople) {
        return name.toUpperCase() + ": " + (grams * forPeople / servings) + " g";
    }
}

public class Ex7GoodPractices {
    // BAD: catches everything and pretends nothing happened.
    static int parseOrZeroSilently(String text) {
        try {
            return Integer.parseInt(text);
        } catch (Exception e) {
            return 0;                                   // the caller never learns about "1O"
        }
    }

    // Expected outcome "not there" -> a return value (-1), like String.indexOf.
    static int findSeat(String[] seats, String name) {
        for (int i = 0; i < seats.length; i++) {
            if (seats[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    public static void main(String[] args) {
        System.out.println("(a) swallowed:");
        String[] prices = {"25", "1O", "40"};           // "1O" has a letter O
        int total = 0;
        for (String p : prices) {
            total += parseOrZeroSilently(p);
        }
        System.out.println("  total = " + total + "   (should be 75, no error shown)");

        System.out.println("(b) fail fast:");
        Ex7LazyRecipe lazy = new Ex7LazyRecipe("soup", 0);   // accepted without complaint...
        try {
            System.out.println(lazy.scaled(300, 4));        // ...and fails much later
        } catch (ArithmeticException e) {
            System.out.println("  lazy, later: ArithmeticException: " + e.getMessage());
        }
        try {
            new Ex7Recipe("soup", 0);
        } catch (IllegalArgumentException e) {
            System.out.println("  validated, at once: " + e.getMessage());
        }
        System.out.println("  " + new Ex7Recipe("soup", 2).scaled(300, 4));

        System.out.println("(c) return value vs exception:");
        String[] seats = {"Ada", "Linus", "Grace"};
        System.out.println("  Linus at " + findSeat(seats, "Linus") + ", Bob at " + findSeat(seats, "Bob"));
        try {
            System.out.println(seats[findSeat(seats, "Bob")]);   // -1 used without a check
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("  -1 used without a check: " + e.getMessage());
        }
    }
}
