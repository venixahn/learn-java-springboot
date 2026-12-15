package com.example.bookshelf;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

// All bookshelf.* settings in one typed, immutable object.
// Spring Boot binds bookshelf.welcome-message to welcomeMessage, bookshelf.max-limit to maxLimit, ...
// from every property source (files, profile files, env vars, command-line args).
// @DefaultValue is used when no source sets the property at all.
// Lesson 43: @Validated checks the constraints at startup; a bad value stops the application.
@ConfigurationProperties("bookshelf")
@Validated
public record BookshelfProperties(
		@DefaultValue("Hello from bookshelf!") @NotBlank String welcomeMessage,
		@DefaultValue("20") @Min(1) int maxLimit,
		@DefaultValue("true") boolean seedData) {
}
