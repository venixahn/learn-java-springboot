// Exercise 3: switch expressions produce a value.
//
// A switch expression must cover every possible input. Without default:
//     String size = switch (code) {
//         case 'S' -> "small";
//         case 'M' -> "medium";
//         case 'L' -> "large";
//     };
// javac says:
//     Ex3SwitchExpression.java:19: error: the switch expression does not cover all possible input values
//             String size = switch (code) {
//                           ^
//     1 error
public class Ex3SwitchExpression {
    public static void main(String[] args) {
        char code = 'M';

        // fixed: a default case covers every other char
        String size = switch (code) {
            case 'S' -> "small";
            case 'M' -> "medium";
            case 'L' -> "large";
            default -> "unknown";
        };
        System.out.println("Size " + code + ": " + size);

        // multiple labels in one case, switching on a String
        String fruit = "lime";
        String color = switch (fruit) {
            case "banana", "lemon" -> "yellow";
            case "lime", "kiwi" -> "green";
            default -> "who knows";
        };
        System.out.println(fruit + " is " + color);

        // a block needs yield to hand back its value
        int month = 2;
        int year = 2024;
        int days = switch (month) {
            case 4, 6, 9, 11 -> 30;
            case 2 -> {
                boolean leap = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0;
                yield leap ? 29 : 28;
            }
            default -> 31;
        };
        System.out.println("Days in 2/" + year + ": " + days);

        // yield also works with old-style colon cases in a switch expression
        int score = 2;
        String medal = switch (score) {
            case 1:
                yield "gold";
            case 2:
                yield "silver";
            case 3:
                yield "bronze";
            default:
                yield "none";
        };
        System.out.println("Place " + score + ": " + medal);
    }
}
