package com.example.ops;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.PreDestroy;

// GET /slow?seconds=3 takes 3 seconds to answer, so a shutdown can arrive while it runs.
@SpringBootApplication
@RestController
public class ShutdownApp {

	private static final Logger log = LoggerFactory.getLogger(ShutdownApp.class);

	public static void main(String[] args) {
		SpringApplication.run(ShutdownApp.class, args);
	}

	@GetMapping("/slow")
	public String slow(@RequestParam int seconds) throws InterruptedException {
		log.info("request started, working {} s", seconds);
		Thread.sleep(seconds * 1000L);
		log.info("request finished");
		return "done after " + seconds + " s\n";
	}

	// Lesson 37's lifecycle callback: runs after the web server has stopped
	@PreDestroy
	void close() {
		log.info("@PreDestroy: closing resources");
	}

}
