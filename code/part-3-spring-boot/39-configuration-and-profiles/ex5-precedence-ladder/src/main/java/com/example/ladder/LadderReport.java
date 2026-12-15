package com.example.ladder;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.PropertySource;
import org.springframework.stereotype.Component;

// Prints which value of ladder.source won, and (with --show-sources)
// every property source of the Environment, highest priority first.
@Component
public class LadderReport implements CommandLineRunner {

	private final ConfigurableEnvironment environment;

	public LadderReport(ConfigurableEnvironment environment) {
		this.environment = environment;
	}

	@Override
	public void run(String... args) {
		System.out.println("ladder.source = " + environment.getProperty("ladder.source"));
		if (environment.containsProperty("show-sources")) {
			int i = 1;
			for (PropertySource<?> source : environment.getPropertySources()) {
				Object value = source.getProperty("ladder.source");
				System.out.printf("%2d. %s%n    ladder.source: %s%n", i++, source.getName(),
						value == null ? "-" : value);
			}
		}
	}

}
