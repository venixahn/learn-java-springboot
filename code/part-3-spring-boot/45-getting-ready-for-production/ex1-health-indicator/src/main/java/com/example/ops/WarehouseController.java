package com.example.ops;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

// Only for this demo: switch the fake warehouse off and on.
@RestController
public class WarehouseController {

	private final Warehouse warehouse;

	public WarehouseController(Warehouse warehouse) {
		this.warehouse = warehouse;
	}

	@PostMapping("/warehouse/down")
	public String down() {
		warehouse.setReachable(false);
		return "warehouse is now unreachable";
	}

	@PostMapping("/warehouse/up")
	public String up() {
		warehouse.setReachable(true);
		return "warehouse is reachable again";
	}

}
