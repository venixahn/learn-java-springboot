package com.example.ops;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Writes three log events: one with an MDC value, one with SLF4J key-value pairs,
// and one with an exception. The format comes from logging.structured.format.console.
@SpringBootApplication
public class LoggingApp implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(LoggingApp.class);

	public static void main(String[] args) {
		SpringApplication.run(LoggingApp.class, args);
	}

	@Override
	public void run(String... args) {
		// MDC (lesson 30): a value attached to every log line of this thread until removed
		MDC.put("orderId", "A-1001");
		try {
			log.info("order received");
		} finally {
			MDC.remove("orderId");
		}

		// SLF4J 2 fluent API: key-value pairs become their own JSON fields
		log.atInfo()
				.setMessage("order shipped")
				.addKeyValue("orderId", "A-1001")
				.addKeyValue("items", 3)
				.log();

		try {
			Integer.parseInt("three");
		} catch (NumberFormatException e) {
			log.warn("bad quantity", e);
		}
	}

}
