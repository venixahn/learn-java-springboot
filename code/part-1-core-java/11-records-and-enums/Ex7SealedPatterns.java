// Exercise 7: a sealed interface with record implementations. A switch with
// record patterns needs no default, because the compiler knows every
// permitted type. Leave one out and it is a compile error, not a runtime bug.
//
// Broken version (in fee(), the case for Ex7Voucher removed):
//     return switch (p) {
//         case Ex7Cash(int cents) -> 0;
//         case Ex7Card(String last4, boolean foreign) -> foreign ? 150 : 30;
//     };
// javac says:
//     Ex7SealedPatterns.java:23: error: the switch expression does not cover all possible input values
//             return switch (p) {
//                    ^
//     1 error
sealed interface Ex7Payment permits Ex7Cash, Ex7Card, Ex7Voucher { }

record Ex7Cash(int cents) implements Ex7Payment { }
record Ex7Card(String last4, boolean foreign) implements Ex7Payment { }
record Ex7Voucher(String code) implements Ex7Payment { }

public class Ex7SealedPatterns {
    static int fee(Ex7Payment p) {
        return switch (p) {
            case Ex7Cash(int cents) -> 0;
            case Ex7Card(String last4, boolean foreign) -> foreign ? 150 : 30;
            case Ex7Voucher(var code) -> code.startsWith("VIP") ? 0 : 10;   // var: type inferred
        };
    }

    static String describe(Ex7Payment p) {
        return switch (p) {
            case Ex7Cash c -> "cash, " + c.cents() + " cents";           // a type pattern
            case Ex7Card(String last4, boolean foreign) ->
                    "card ending " + last4 + (foreign ? " (foreign)" : "");
            case Ex7Voucher v -> "voucher " + v.code();
        };
    }

    public static void main(String[] args) {
        Ex7Payment[] payments = {
            new Ex7Cash(1250),
            new Ex7Card("4242", false),
            new Ex7Card("0005", true),
            new Ex7Voucher("VIP-7"),
            new Ex7Voucher("SPRING10")
        };
        for (Ex7Payment p : payments) {
            System.out.println(describe(p) + " -> fee " + fee(p));
        }
    }
}
