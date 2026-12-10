// Full example: a sales report built from stream pipelines over a list of
// records: mapToInt/sum, sorted with a comparator and limit, distinct and
// joining, groupingBy into a TreeMap with summingInt and mapping,
// partitioningBy, filter/average/orElse, and anyMatch.
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

record Sale(String region, String product, String category, int units, int unitCents) {
    int totalCents() {
        return units * unitCents;
    }
}

public class SalesReport {
    static String money(int cents) {
        return String.format("%d.%02d", cents / 100, cents % 100);
    }

    public static void main(String[] args) {
        List<Sale> sales = List.of(
                new Sale("North", "pen", "office", 40, 120),
                new Sale("South", "laptop", "tech", 2, 89900),
                new Sale("North", "mouse", "tech", 10, 1550),
                new Sale("East", "paper", "office", 25, 450),
                new Sale("South", "pen", "office", 60, 120),
                new Sale("East", "monitor", "tech", 3, 17900),
                new Sale("North", "chair", "furniture", 4, 7900),
                new Sale("East", "desk", "furniture", 1, 24900));

        int revenue = sales.stream()
                .mapToInt(Sale::totalCents)
                .sum();
        System.out.println("revenue:        " + money(revenue));

        List<String> top3 = sales.stream()
                .sorted(Comparator.comparingInt(Sale::totalCents).reversed())
                .limit(3)
                .map(s -> s.product() + " " + money(s.totalCents()))
                .toList();
        System.out.println("top 3:          " + top3);

        String categories = sales.stream()
                .map(Sale::category)
                .distinct()
                .sorted()
                .collect(Collectors.joining(", ", "[", "]"));
        System.out.println("categories:     " + categories);

        Map<String, Integer> byCategory = sales.stream()
                .collect(Collectors.groupingBy(Sale::category, TreeMap::new,
                        Collectors.summingInt(Sale::totalCents)));
        byCategory.forEach((cat, cents) ->
                System.out.printf("  %-10s %9s%n", cat, money(cents)));

        Map<String, List<String>> productsByRegion = sales.stream()
                .collect(Collectors.groupingBy(Sale::region, TreeMap::new,
                        Collectors.mapping(Sale::product, Collectors.toList())));
        System.out.println("by region:      " + productsByRegion);

        Map<Boolean, Long> bigOrSmall = sales.stream()
                .collect(Collectors.partitioningBy(s -> s.totalCents() >= 10000,
                        Collectors.counting()));
        System.out.println("100.00 or more: " + bigOrSmall);

        double avgUnits = sales.stream()
                .filter(s -> s.category().equals("office"))
                .mapToInt(Sale::units)
                .average()
                .orElse(0);
        System.out.println("avg office units: " + avgUnits);

        boolean anyHuge = sales.stream().anyMatch(s -> s.units() > 50);
        System.out.println("any sale over 50 units? " + anyHuge);
    }
}
