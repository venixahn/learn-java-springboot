package com.example.today;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

// The full application context (no real server: MOCK is the default web environment),
// with one property set for this test and the Clock bean replaced by a fixed one.
@SpringBootTest(properties = "app.greeting=Hi from a test.")
@AutoConfigureMockMvc
class FixedClockTest {

	@TestBean
	Clock clock; // replaced by what the static method clock() below returns

	static Clock clock() {
		return Clock.fixed(Instant.parse("2026-01-01T09:00:00Z"), ZoneOffset.UTC);
	}

	@Autowired
	MockMvcTester mvc;

	@Autowired
	ApplicationContext context;

	@Test
	void todayUsesTheFixedClockAndTheTestProperty() {
		System.out.println("FixedClockTest      context " + Integer.toHexString(System.identityHashCode(context)));
		assertThat(mvc.get().uri("/today"))
				.hasStatusOk()
				.hasBodyTextEqualTo("Hi from a test. Today is 2026-01-01.");
	}

}
