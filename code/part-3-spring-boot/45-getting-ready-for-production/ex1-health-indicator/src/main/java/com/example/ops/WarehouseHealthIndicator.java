package com.example.ops;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

// A health indicator is a bean that answers "am I OK?". Boot names the component after
// the bean name without the "HealthIndicator" suffix: warehouseHealthIndicator -> "warehouse".
@Component
public class WarehouseHealthIndicator implements HealthIndicator {

	private final Warehouse warehouse;

	public WarehouseHealthIndicator(Warehouse warehouse) {
		this.warehouse = warehouse;
	}

	@Override
	public Health health() {
		if (warehouse.isReachable()) {
			return Health.up().withDetail("url", "http://warehouse.internal").build();
		}
		return Health.down().withDetail("error", "connection refused").build();
	}

}
