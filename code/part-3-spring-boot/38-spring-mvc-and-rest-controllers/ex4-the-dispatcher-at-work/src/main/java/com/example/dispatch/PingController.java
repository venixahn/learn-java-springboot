package com.example.dispatch;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PingController {

	@GetMapping({"/ping", "/health-check"})
	public String ping() {
		return "pong";
	}

}
