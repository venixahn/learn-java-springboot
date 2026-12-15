package com.example.context;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// What "managed" entities mean: one object per row per transaction, and automatic UPDATEs.
@SpringBootApplication
public class ContextApp {

	public static void main(String[] args) {
		SpringApplication.run(ContextApp.class, args);
	}

}
