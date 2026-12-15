package com.example.today;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

// A real Tomcat on a free port, called with the JDK's own HttpClient (lesson 32).
// The "test" profile loads src/test/resources/application-test.properties.
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RandomPortTest {

	@LocalServerPort
	int port;

	@Autowired
	ApplicationContext context;

	@Test
	void realHttpRequest() throws Exception {
		System.out.printf("%-19s context %s, port %d%n", "RandomPortTest",
				Integer.toHexString(System.identityHashCode(context)), port);
		try (HttpClient http = HttpClient.newHttpClient()) {
			HttpResponse<String> response = http.send(
					HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/today")).build(),
					HttpResponse.BodyHandlers.ofString());
			System.out.println("    " + response.statusCode() + " " + response.body());
			assertThat(response.statusCode()).isEqualTo(200);
			assertThat(response.body()).startsWith("Hello from the test profile.");
		}
	}

}
