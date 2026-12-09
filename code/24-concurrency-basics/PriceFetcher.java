// Full example: "fetch" a price from several shops at the same time, one
// virtual thread per shop. Each fetch is simulated with a sleep (standing in
// for a slow network call). The shops finish in a different order than they
// were asked, but the results are read from the Futures in list order, so
// the output is the same on every run.
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

record Shop(String name, int delayMs, Integer priceCents) {}   // priceCents null = shop offline

record Quote(String shop, int priceCents) {
    String price() {
        return String.format("%d.%02d", priceCents / 100, priceCents % 100);
    }
}

public class PriceFetcher {
    static final List<Shop> SHOPS = List.of(
            new Shop("BookBarn", 300, 1999),
            new Shop("PageHub", 100, 1849),
            new Shop("ReadMore", 200, null),
            new Shop("InkWell", 50, 2125),
            new Shop("Novelty", 250, 1849));

    // Simulated network call: blocks for a while, then answers or fails.
    static Quote fetch(Shop shop) throws InterruptedException {
        Thread.sleep(Duration.ofMillis(shop.delayMs()));
        if (shop.priceCents() == null) {
            throw new IllegalStateException(shop.name() + " is offline");
        }
        return new Quote(shop.name(), shop.priceCents());
    }

    public static void main(String[] args) throws InterruptedException {
        List<Callable<Quote>> calls = new ArrayList<>();
        for (Shop shop : SHOPS) {
            calls.add(() -> fetch(shop));
        }

        List<Future<Quote>> futures;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            futures = executor.invokeAll(calls);        // waits until every call is done
        }

        List<Quote> quotes = new ArrayList<>();
        for (int i = 0; i < futures.size(); i++) {
            String shop = SHOPS.get(i).name();
            try {
                Quote q = futures.get(i).get();
                quotes.add(q);
                System.out.printf("%-9s ok      %s%n", shop, q.price());
            } catch (ExecutionException e) {
                System.out.printf("%-9s failed  %s%n", shop, e.getCause().getMessage());
            }
        }

        Optional<Quote> cheapest = quotes.stream()
                .min(Comparator.comparingInt(Quote::priceCents)
                        .thenComparing(Quote::shop));
        System.out.println("answers: " + quotes.size() + " of " + SHOPS.size());
        System.out.println("cheapest: " + cheapest.map(q -> q.shop() + " at " + q.price()).orElse("none"));

        int slowest = SHOPS.stream().mapToInt(Shop::delayMs).max().orElse(0);
        int total = SHOPS.stream().mapToInt(Shop::delayMs).sum();
        System.out.println("simulated waits: " + total + " ms one after another, "
                + slowest + " ms (the slowest) in parallel");
    }
}
