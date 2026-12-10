// Exercise 7: small methods with one job and clear names.
//
// printDayOfYear reads almost like a sentence because the details live in
// isValidDate, dayOfYear and daysInMonth. Each piece is easy to check on its own.
public class Ex7SmallMethods {
    public static void main(String[] args) {
        System.out.println("isLeapYear(2024) = " + isLeapYear(2024));
        System.out.println("isLeapYear(1900) = " + isLeapYear(1900));
        System.out.println("isLeapYear(2000) = " + isLeapYear(2000));
        System.out.println("daysInMonth(2, 2025) = " + daysInMonth(2, 2025));
        System.out.println("daysInMonth(2, 2024) = " + daysInMonth(2, 2024));
        printDayOfYear(2026, 12, 8);
        printDayOfYear(2024, 12, 31);
        printDayOfYear(2025, 2, 30);
    }

    static boolean isLeapYear(int year) {
        return (year % 4 == 0 && year % 100 != 0) || year % 400 == 0;
    }

    static int daysInMonth(int month, int year) {
        return switch (month) {
            case 2 -> isLeapYear(year) ? 29 : 28;
            case 4, 6, 9, 11 -> 30;
            default -> 31;
        };
    }

    static boolean isValidDate(int year, int month, int day) {
        return month >= 1 && month <= 12 && day >= 1 && day <= daysInMonth(month, year);
    }

    static int dayOfYear(int year, int month, int day) {
        int total = day;
        for (int m = 1; m < month; m++) {
            total += daysInMonth(m, year);
        }
        return total;
    }

    static void printDayOfYear(int year, int month, int day) {
        String date = "%d-%02d-%02d".formatted(year, month, day);
        if (!isValidDate(year, month, day)) {
            System.out.println(date + " is not a valid date");
            return;
        }
        System.out.println(date + " is day " + dayOfYear(year, month, day));
    }
}
