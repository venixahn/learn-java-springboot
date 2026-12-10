// Exercise 2: classic switch statements fall through without break.
//
// Once a case label matches, execution continues into the following cases
// until it hits a break (or the end of the switch).
public class Ex2FallThrough {
    public static void main(String[] args) {
        int level = 2;

        System.out.println("Missing breaks, level 2:");
        switch (level) {
            case 1:
                System.out.println("  beginner");
            case 2:
                System.out.println("  intermediate");
            case 3:
                System.out.println("  advanced");
            default:
                System.out.println("  unknown");
        }

        System.out.println("With breaks, level 2:");
        switch (level) {
            case 1:
                System.out.println("  beginner");
                break;
            case 2:
                System.out.println("  intermediate");
                break;
            case 3:
                System.out.println("  advanced");
                break;
            default:
                System.out.println("  unknown");
        }

        // Fall-through on purpose: empty cases share the code below them
        int month = 4;
        int days;
        switch (month) {
            case 4:
            case 6:
            case 9:
            case 11:
                days = 30;
                break;
            case 2:
                days = 28;
                break;
            default:
                days = 31;
        }
        System.out.println("Month 4 has " + days + " days");

        // Arrow cases never fall through, so no break is needed
        System.out.println("Arrow switch, level 2:");
        switch (level) {
            case 1 -> System.out.println("  beginner");
            case 2 -> System.out.println("  intermediate");
            case 3 -> System.out.println("  advanced");
            default -> System.out.println("  unknown");
        }
    }
}
