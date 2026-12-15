package com.example.greet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

// The same checks in the AssertJ style (Spring Framework 6.2+): assertThat(request) ...
@WebMvcTest(GreetingController.class)
class MockMvcTesterTest {

	@Autowired
	MockMvcTester mvc;

	@MockitoBean
	GreetingService service;

	@Test
	void greetsByName() {
		when(service.greet("Ann")).thenReturn("Hi Ann (from a mock)");

		assertThat(mvc.get().uri("/greet").param("name", "Ann"))
				.hasStatusOk()
				.hasContentType(MediaType.APPLICATION_JSON)
				.bodyJson().isStrictlyEqualTo("""
						{"name":"Ann","text":"Hi Ann (from a mock)"}""");
	}

	@Test
	void missingNameIs400() {
		assertThat(mvc.get().uri("/greet")).hasStatus4xxClientError();
	}

	@Test
	void aWrongExpectationFailsWithAReadableMessage() {
		when(service.greet("Ann")).thenReturn("Hi Ann");

		// Fails on purpose: we catch the AssertionError and print it.
		AssertionError error = assertThrows(AssertionError.class,
				() -> assertThat(mvc.get().uri("/greet").param("name", "Ann"))
						.bodyJson().extractingPath("$.text").isEqualTo("Hello, Ann!"));
		System.out.println("failed check says:");
		System.out.println(error.getMessage().strip());
	}

}
