package com.example.tx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Lesson 41's "insert two rows, the second one fails" experiment, with and without @Transactional.
@SpringBootApplication
public class TxApp {

	public static void main(String[] args) {
		SpringApplication.run(TxApp.class, args);
	}

}
