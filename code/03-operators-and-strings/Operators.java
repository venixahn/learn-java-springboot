public class Operators {
    public static void main(String[] args) {
        int totalSeconds = 7_384;

        // / and % together split a number into units
        int hours   = totalSeconds / 3600;
        int minutes = totalSeconds % 3600 / 60;   // % and / have the same precedence: left to right
        int seconds = totalSeconds % 60;

        int laps = 0;
        laps++;                                   // 1
        laps += 2;                                // 3

        boolean longRun = hours >= 2;
        boolean finished = laps >= 3 && totalSeconds > 0;
        String badge = longRun && finished ? "Marathoner" : "Jogger";

        System.out.println("Time:     " + hours + "h " + minutes + "m " + seconds + "s");
        System.out.println("Laps:     " + laps);
        System.out.println("Long run: " + longRun);
        System.out.println("Badge:    " + badge);
        System.out.println("Avg/lap:  " + totalSeconds / laps + "s (int division)");
        System.out.println("Avg/lap:  " + (double) totalSeconds / laps + "s");
    }
}
