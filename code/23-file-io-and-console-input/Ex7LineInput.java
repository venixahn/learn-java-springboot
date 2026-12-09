// Exercise 7: System.in at the byte level, then line by line with
// BufferedReader. readLine() returns null when the input ends (end of the
// piped text, or Ctrl+D in a Linux terminal). System.console() is null when
// input or output is redirected.
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class Ex7LineInput {
    public static void main(String[] args) throws IOException {
        System.out.println("console: " + System.console());

        // System.in.read() returns one byte (0-255), or -1 at end of input
        System.out.print("first line as bytes:");
        int b;
        while ((b = System.in.read()) != -1 && b != '\n') {
            System.out.print(" " + b);
        }
        System.out.println();

        // InputStreamReader decodes bytes to chars; BufferedReader adds readLine()
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        int total = 0;
        int numbers = 0;
        String line;
        while ((line = in.readLine()) != null) {
            line = line.strip();
            if (line.isEmpty()) {
                continue;
            }
            try {
                total += Integer.parseInt(line);
                numbers++;
            } catch (NumberFormatException e) {
                System.out.println("skipped: " + e.getMessage());
            }
        }
        System.out.println("readLine() returned null: " + numbers + " numbers, total " + total);
    }
}
