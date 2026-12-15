package com.example.bookshelf;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// All bookshelf.* settings in one typed, immutable object.
// Spring Boot binds bookshelf.welcome-message to welcomeMessage, bookshelf.max-limit to maxLimit, ...
// from every property source (files, profile files, env vars, command-line args).
// @DefaultValue is used when no source sets the property at all.
@ConfigurationProperties("bookshelf")
public record BookshelfProperties(
		@DefaultValue("Hello from bookshelf!") String welcomeMessage,
		@DefaultValue("20") int maxLimit,
		@DefaultValue("true") boolean seedData) {
}
