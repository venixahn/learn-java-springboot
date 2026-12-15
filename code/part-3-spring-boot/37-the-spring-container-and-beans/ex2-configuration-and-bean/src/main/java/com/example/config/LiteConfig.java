package com.example.config;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// proxyBeanMethods = false: no proxy subclass. counter() is then an ordinary method,
// and calling it directly creates a new object every time (the context still holds one bean).
@Configuration(proxyBeanMethods = false)
public class LiteConfig {

	@Bean
	public AtomicInteger counter() {
		return new AtomicInteger();
	}

}
