package com.example.today;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TodayController {

	private final Clock clock;
	private final String greeting;

	public TodayController(Clock clock, @Value("${app.greeting}") String greeting) {
		this.clock = clock;
		this.greeting = greeting;
	}

	@GetMapping("/today")
	public String today() {
		return greeting + " Today is " + LocalDate.now(clock) + ".";
	}

}
