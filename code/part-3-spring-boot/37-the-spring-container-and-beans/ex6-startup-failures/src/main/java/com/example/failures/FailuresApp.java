package com.example.failures;

import org.springframework.boot.SpringApplication;

import com.example.failures.ambiguous.AmbiguousSetup;
import com.example.failures.cycle.CycleSetup;
import com.example.failures.missing.MissingSetup;

// Starts three broken applications, one after another. Each setup class scans only
// its own sub-package. Boot logs a failure report; we print the exception it throws.
public class FailuresApp {

	public static void main(String[] args) {
		start("1) missing", MissingSetup.class);
		start("2) ambiguous", AmbiguousSetup.class);
		start("3) cycle", CycleSetup.class);
	}

	static void start(String label, Class<?> setup) {
		System.out.println(label);
		try {
			SpringApplication.run(setup).close();
			System.out.println("  started fine");
		} catch (RuntimeException e) {
			System.out.println("  throws " + e.getClass().getSimpleName());
		}
	}

}
