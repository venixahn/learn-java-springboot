package com.example.bookshelf;

import java.time.Clock;
import java.time.ZoneOffset;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// A configuration class: its @Bean methods create beans "by hand".
// Clock is a JDK class we cannot annotate with @Component, so a @Bean method makes it a bean.
@Configuration
public class AppConfig {

	@Bean
	public Clock clock() {
		return Clock.system(ZoneOffset.UTC);
	}

}
