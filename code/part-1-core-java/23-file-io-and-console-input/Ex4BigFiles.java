// Exercise 4: files too big to load at once. Files.lines gives a lazy
// Stream<String> that reads as it goes and holds the file open, so it belongs
// in try-with-resources. BufferedReader/BufferedWriter work line by line.
// Reads orders.csv from the working directory, so run it from this folder.
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class Ex4BigFiles {
    public static void main(String[] args) throws IOException {
        Path csv = Path.of("orders.csv");

        // 1) Files.lines + stream operations (lesson 16)
        try (Stream<String> lines = Files.lines(csv)) {
            long londonOrders = lines.filter(line -> line.contains(",London,")).count();
            System.out.println("London orders: " + londonOrders);
        }

        // 2) laziness: only the lines up to the first match are read
        try (Stream<String> lines = Files.lines(csv)) {
            String firstTea = lines
                    .peek(line -> System.out.println("  read: " + line))
                    .filter(line -> line.contains("Tea"))
                    .findFirst()
                    .orElse("none");
            System.out.println("first tea order: " + firstTea);
        }

        // 3) BufferedReader: readLine() returns null at end of file
        int lineNo = 0;
        int blank = 0;
        try (BufferedReader in = Files.newBufferedReader(csv)) {
            String line;
            while ((line = in.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) {
                    blank++;
                }
            }
        }
        System.out.println("BufferedReader: " + lineNo + " lines, " + blank + " blank");

        // 4) BufferedWriter: write + newLine, flushed and closed by try-with-resources
        Path tmp = Files.createTempDirectory("ex4-");
        Path out = tmp.resolve("customers.txt");
        try (Stream<String> lines = Files.lines(csv);
             BufferedWriter writer = Files.newBufferedWriter(out)) {
            for (String name : lines.skip(1)
                    .filter(line -> !line.isBlank())
                    .map(line -> line.split(",")[1])
                    .distinct()
                    .sorted()
                    .toList()) {
                writer.write(name);
                writer.newLine();
            }
        }
        System.out.println(tmp.relativize(out) + ": " + Files.readAllLines(out));

        Files.delete(out);
        Files.delete(tmp);
    }
}
