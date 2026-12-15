package com.example.ops;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.springframework.stereotype.Service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

// The three basic meter types of Micrometer, registered in Boot's MeterRegistry bean:
//   Counter - only goes up (orders placed), one time series per tag value
//   Timer   - how often and how long (packing an order)
//   Gauge   - a current value read on demand (orders waiting to ship)
@Service
public class OrderService {

	private final MeterRegistry registry;
	private final Timer packingTimer;
	private final Queue<String> waiting = new ConcurrentLinkedQueue<>();

	public OrderService(MeterRegistry registry) {
		this.registry = registry;
		this.packingTimer = Timer.builder("shop.packing").description("Time to pack an order").register(registry);
		Gauge.builder("shop.orders.waiting", waiting, Queue::size).register(registry);
	}

	public String place(String item) {
		// Same name + same tags = the same counter: register() returns the existing one
		Counter.builder("shop.orders").tag("item", item).register(registry).increment();
		packingTimer.record(() -> sleep(item.length() * 10L)); // pretend work: 10 ms per letter
		waiting.add(item);
		return "ordered " + item + ", " + waiting.size() + " waiting";
	}

	public String ship() {
		String item = waiting.poll();
		return item == null ? "nothing to ship" : "shipped " + item + ", " + waiting.size() + " waiting";
	}

	private static void sleep(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

}
