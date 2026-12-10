// Exercise 3: several catch blocks are tried top to bottom, and the first one
// whose type matches wins. NumberFormatException is a subclass of
// IllegalArgumentException, so the more specific catch must come first.
//
// Broken version (general catch first):
//     } catch (IllegalArgumentException e) {
//         return "bad argument: " + e.getMessage();
//     } catch (NumberFormatException e) {
//         return "not a number: " + e.getMessage();
//     }
// javac says:
//     Ex3CatchOrder.java:35: error: exception NumberFormatException has already been caught
//         } catch (NumberFormatException e) {
//           ^
//     1 error
//
// Multi-catch types must not be related: writing
//     catch (NumberFormatException | IllegalArgumentException e)
// gives "error: Alternatives in a multi-catch statement cannot be related by subclassing".
public class Ex3CatchOrder {
    static int perPerson(String total, String people) {
        int t = Integer.parseInt(total);
        int p = Integer.parseInt(people);
        if (t < 0) {
            throw new IllegalArgumentException("total must not be negative");
        }
        return t / p;                                    // p == 0 -> ArithmeticException
    }

    static String split(String total, String people) {
        try {
            return "each pays " + perPerson(total, people);
        } catch (NumberFormatException e) {              // specific first...
            return "not a number: " + e.getMessage();
        } catch (IllegalArgumentException e) {           // ...then its superclass
            return "bad argument: " + e.getMessage();
        } catch (ArithmeticException e) {
            return "math problem: " + e.getMessage();
        }
    }

    // Multi-catch: one block for unrelated types that are handled the same way.
    static String splitShort(String total, String people) {
        try {
            return "each pays " + perPerson(total, people);
        } catch (NumberFormatException | ArithmeticException e) {
            return "can't split: " + e.getClass().getSimpleName();
        }
    }

    public static void main(String[] args) {
        System.out.println(split("90", "3"));
        System.out.println(split("90", "x"));
        System.out.println(split("-90", "3"));
        System.out.println(split("90", "0"));
        System.out.println(splitShort("90", "x"));
        System.out.println(splitShort("90", "0"));
    }
}
