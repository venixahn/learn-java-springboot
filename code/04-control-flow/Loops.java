public class Loops {
    public static void main(String[] args) {
        // do-while: run the body first, then check (always runs at least once)
        int number = 4_096;
        int digitSum = 0;
        do {
            digitSum += number % 10;   // last digit
            number /= 10;              // drop the last digit
        } while (number != 0);
        System.out.println("Digit sum of 4096: " + digitSum);

        // nested for loops: a small multiplication table
        for (int row = 1; row <= 3; row++) {
            for (int col = 1; col <= 4; col++) {
                System.out.printf("%4d", row * col);
            }
            System.out.println();
        }

        // enhanced for over the chars of a String, with continue
        String word = "Programming";
        int vowels = 0;
        for (char ch : word.toLowerCase().toCharArray()) {
            if ("aeiou".indexOf(ch) == -1) {
                continue;              // not a vowel: skip to the next char
            }
            vowels++;
        }
        System.out.println("Vowels in " + word + ": " + vowels);
    }
}
