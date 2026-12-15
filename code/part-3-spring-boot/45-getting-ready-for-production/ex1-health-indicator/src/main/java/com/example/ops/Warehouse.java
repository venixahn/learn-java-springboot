package com.example.ops;

import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.stereotype.Component;

// Stands in for a remote system the app depends on (a stock service, a payment provider...).
// Whether it is "reachable" can be switched at runtime through WarehouseController.
@Component
public class Warehouse {

	private final AtomicBoolean reachable = new AtomicBoolean(true);

	public boolean isReachable() {
		return reachable.get();
	}

	public void setReachable(boolean value) {
		reachable.set(value);
	}

}
