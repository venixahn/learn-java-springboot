package com.example.value;

import java.time.Duration;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// @Value injects one setting at a time. ${name} is a placeholder that Spring
// looks up in the Environment; ${name:default} supplies a value when nothing sets it.
// The text is converted to the parameter type (int, Duration, List...).
@Component
public class Greeter {

	private final String text;
	private final int repeat;
	private final List<String> names;
	private final Duration timeout;

	public Greeter(@Value("${greeting.text}") String text,
			@Value("${greeting.repeat:1}") int repeat,
			@Value("${greeting.names}") List<String> names,
			@Value("${greeting.timeout}") Duration timeout) {
		this.text = text;
		this.repeat = repeat;
		this.names = names;
		this.timeout = timeout;
	}

	public void greetAll() {
		System.out.println("repeat=" + repeat + ", names=" + names + " (" + names.size()
				+ " items), timeout=" + timeout + " = " + timeout.toMillis() + " ms");
		for (int i = 0; i < repeat; i++) {
			System.out.println(text + ", " + String.join(" and ", names) + "!");
		}
	}

}
