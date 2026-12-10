// Full example: read orders.csv (UTF-8, with a header, a blank line and one
// bad row), total the sales per city, write a report file, then read it back.
// The report goes into a temporary folder that is deleted at the end; only the
// file name is printed, so the output is the same on every run.
// Run from this folder: java -cp out SalesReport
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

record Order(int id, String customer, String city, String item, int quantity, int unitCents) {
    int totalCents() {
        return quantity * unitCents;
    }

    // "1001,Ada,London,Notebook,3,450" -> Order; throws on a malformed row
    static Order parse(String line) {
        String[] f = line.split(",");
        if (f.length != 6) {
            throw new IllegalArgumentException("expected 6 fields, got " + f.length);
        }
        return new Order(Integer.parseInt(f[0]), f[1], f[2], f[3],
                Integer.parseInt(f[4]), Integer.parseInt(f[5]));
    }
}

public class SalesReport {
    public static void main(String[] args) throws IOException {
        Path input = Path.of("orders.csv");          // relative: depends on the working dir
        List<Order> orders;
        try {
            orders = load(input);
        } catch (NoSuchFileException e) {
            System.out.println("cannot find " + e.getFile()
                    + " in the working directory; run from code/part-1-core-java/23-file-io-and-console-input");
            return;
        }
        System.out.println("loaded " + orders.size() + " orders from " + input);

        List<String> report = buildReport(orders);

        Path tmp = Files.createTempDirectory("sales-");
        Path out = tmp.resolve("report.txt");
        try {
            Files.write(out, report);                    // UTF-8, one line per element
            System.out.println("wrote " + tmp.relativize(out) + ": "
                    + Files.readAllLines(out).size() + " lines, " + Files.size(out) + " bytes");
            System.out.println("---");
            System.out.print(Files.readString(out));
            System.out.println("---");
        } finally {
            Files.deleteIfExists(out);
            Files.deleteIfExists(tmp);
        }
    }

    static List<Order> load(Path file) throws IOException {
        List<Order> orders = new ArrayList<>();
        try (BufferedReader in = Files.newBufferedReader(file)) {
            in.readLine();                               // skip the header row
            int lineNo = 1;
            String line;
            while ((line = in.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    orders.add(Order.parse(line));
                } catch (IllegalArgumentException e) { // NumberFormatException is one too
                    System.out.println("skipping line " + lineNo + " (" + e.getMessage() + "): " + line);
                }
            }
        }
        return orders;
    }

    static List<String> buildReport(List<Order> orders) {
        Map<String, Integer> byCity = new TreeMap<>();
        Map<String, Integer> byItem = new TreeMap<>();
        for (Order o : orders) {
            byCity.merge(o.city(), o.totalCents(), Integer::sum);
            byItem.merge(o.item(), o.quantity(), Integer::sum);
        }
        int grand = orders.stream().mapToInt(Order::totalCents).sum();

        List<String> lines = new ArrayList<>();
        lines.add("Sales by city");
        byCity.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .forEach(e -> lines.add("  " + money(e.getValue()) + "  " + e.getKey()));
        lines.add("Units by item");
        byItem.forEach((item, units) -> lines.add("  " + String.format("%3d", units) + "  " + item));
        Order biggest = orders.stream().max(Comparator.comparingInt(Order::totalCents)).orElseThrow();
        lines.add("Biggest order: #" + biggest.id() + " by " + biggest.customer()
                + ", " + money(biggest.totalCents()).strip());
        lines.add("Total: " + money(grand).strip() + " from " + orders.size() + " orders");
        return lines;
    }

    // 1234 -> "   12.34"; integer cents, so no locale-dependent %f
    static String money(int cents) {
        return String.format("%5d.%02d", cents / 100, cents % 100);
    }
}
