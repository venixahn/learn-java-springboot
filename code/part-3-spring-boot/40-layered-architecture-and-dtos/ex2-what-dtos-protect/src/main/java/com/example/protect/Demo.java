package com.example.protect;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

// Plays the part of Spring MVC: reads request JSON and writes response JSON with the
// JsonMapper that Spring Boot configured (the same one @RequestBody uses in a web app).
@Component
public class Demo implements CommandLineRunner {

	private final JsonMapper json;
	private final AccountService service;

	public Demo(JsonMapper json, AccountService service) {
		this.json = json;
		this.service = service;
	}

	@Override
	public void run(String... args) {
		Account admin = service.admin();

		System.out.println("--- 1. GET /accounts/1, answered with the domain object");
		System.out.println(json.writeValueAsString(admin));
		System.out.println("--- 1. GET /accounts/1, answered with AccountResponse");
		System.out.println(json.writeValueAsString(AccountResponse.from(admin)));

		String body = """
				{"id":1,"username":"eve","password":"s3cret","role":"ADMIN"}""";
		System.out.println();
		System.out.println("--- 2. POST /accounts with " + body);
		System.out.println("read into Account:       " + json.readValue(body, Account.class));
		SignUpRequest request = json.readValue(body, SignUpRequest.class);
		System.out.println("read into SignUpRequest: " + request);
		Account created = service.signUp(request.username(), request.password());
		System.out.println("service.signUp(...):     " + created);
		System.out.println("response:                " + json.writeValueAsString(AccountResponse.from(created)));

		System.out.println();
		System.out.println("FAIL_ON_UNKNOWN_PROPERTIES enabled? "
				+ json.isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES));
	}

}
