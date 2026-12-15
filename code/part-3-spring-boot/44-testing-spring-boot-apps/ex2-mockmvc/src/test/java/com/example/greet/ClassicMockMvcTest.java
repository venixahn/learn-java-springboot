package com.example.greet;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// The classic style: perform(request), then andExpect(...) with static "matcher" methods.
@WebMvcTest(GreetingController.class)
class ClassicMockMvcTest {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	GreetingService service;

	@Test
	void greetsByName() throws Exception {
		when(service.greet("Ann")).thenReturn("Hi Ann (from a mock)");

		mvc.perform(get("/greet").param("name", "Ann"))
				.andDo(print()) // writes the whole request and response to System.out
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.name").value("Ann"))
				.andExpect(jsonPath("$.text").value("Hi Ann (from a mock)"));
	}

	@Test
	void missingNameIs400() throws Exception {
		mvc.perform(get("/greet"))
				.andExpect(status().isBadRequest());
	}

}
