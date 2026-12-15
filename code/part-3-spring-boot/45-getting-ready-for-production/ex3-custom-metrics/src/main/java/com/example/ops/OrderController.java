package com.example.ops;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

	private final OrderService service;

	public OrderController(OrderService service) {
		this.service = service;
	}

	@PostMapping("/orders")
	public String order(@RequestParam String item) {
		return service.place(item);
	}

	@PostMapping("/shipments")
	public String ship() {
		return service.ship();
	}

}
