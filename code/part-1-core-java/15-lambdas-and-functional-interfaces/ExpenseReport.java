// Full example: a small expense report built from lambdas and method
// references: composed predicates, a Function for formatting, Map.merge
// and computeIfAbsent for totals, a Comparator chain for sorting, and a
// higher-order method that takes a predicate.
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;

record Expense(String person, String category, int cents) { }

public class ExpenseReport {
    static final Function<Integer, String> MONEY =
            c -> String.format("%d.%02d", c / 100, c % 100);

    // Higher-order: the caller decides which expenses count.
    static List<Expense> select(List<Expense> all, Predicate<Expense> rule) {
        List<Expense> out = new ArrayList<>();
        for (Expense e : all) {
            if (rule.test(e)) {
                out.add(e);
            }
        }
        return out;
    }

    public static void main(String[] args) {
        List<Expense> expenses = new ArrayList<>(List.of(
                new Expense("Ana", "food", 1250),
                new Expense("Ben", "travel", 8900),
                new Expense("Ana", "travel", 4300),
                new Expense("Cleo", "food", 780),
                new Expense("Ben", "food", 2100),
                new Expense("Cleo", "office", 0),
                new Expense("Ana", "office", 3999)));

        expenses.removeIf(e -> e.cents() == 0);           // drop empty entries

        Predicate<Expense> isFood = e -> e.category().equals("food");
        Predicate<Expense> isBig = e -> e.cents() >= 2000;
        System.out.println("food:         " + select(expenses, isFood).size());
        System.out.println("big:          " + select(expenses, isBig).size());
        System.out.println("big, no food: " + select(expenses, isBig.and(isFood.negate())).size());

        Map<String, Integer> totals = new TreeMap<>();
        Map<String, List<String>> categories = new TreeMap<>();
        for (Expense e : expenses) {
            totals.merge(e.person(), e.cents(), Integer::sum);
            categories.computeIfAbsent(e.person(), p -> new ArrayList<>()).add(e.category());
        }
        totals.forEach((person, cents) ->
                System.out.println(person + " spent " + MONEY.apply(cents) + " on " + categories.get(person)));

        expenses.sort(Comparator.comparing(Expense::category)
                .thenComparing(Expense::cents, Comparator.reverseOrder()));
        System.out.println("by category, biggest first:");
        expenses.forEach(e -> System.out.printf("  %-7s %-5s %8s%n",
                e.category(), e.person(), MONEY.apply(e.cents())));

        Function<Expense, String> who = Expense::person;
        Function<Expense, String> shout = who.andThen(String::toUpperCase).andThen(s -> s + "!");
        Expense biggest = Collections.max(expenses, Comparator.comparingInt(Expense::cents));
        System.out.println("biggest single expense: " + shout.apply(biggest));
    }
}
