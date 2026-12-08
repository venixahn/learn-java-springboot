public class Conditions {
    public static void main(String[] args) {
        int age = 34;
        String day = "SAT";

        // if / else if / else: the first true condition wins
        int price;
        if (age < 6) {
            price = 0;
        } else if (age < 18) {
            price = 8;
        } else if (age >= 65) {
            price = 9;
        } else {
            price = 12;
        }

        // switch expression with multiple labels per case
        String dayType = switch (day) {
            case "SAT", "SUN" -> "weekend";
            case "MON", "TUE", "WED", "THU", "FRI" -> "weekday";
            default -> "unknown";
        };

        // a block in a switch expression hands back its value with yield
        int surcharge = switch (dayType) {
            case "weekend" -> {
                System.out.println("(weekend surcharge applied)");
                yield 3;
            }
            default -> 0;
        };

        int total = price + surcharge;
        System.out.println("Age " + age + " on " + day + " (" + dayType + ")");
        System.out.println("Price: " + price + " + " + surcharge + " = " + total);
        if (total > 10 && !dayType.equals("weekday")) {
            System.out.println("Tip: weekdays are cheaper");
        }
    }
}
