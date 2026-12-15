package com.example.relaxed;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class MailReport implements CommandLineRunner {

	private final MailProperties mail;
	private final String fromViaValue;

	// @Value with the canonical (lower-case, dashed) name gets relaxed env-var lookup too.
	public MailReport(MailProperties mail, @Value("${mail.from-address}") String fromViaValue) {
		this.mail = mail;
		this.fromViaValue = fromViaValue;
	}

	@Override
	public void run(String... args) {
		System.out.println(mail);
		System.out.println("@Value(\"${mail.from-address}\") = " + fromViaValue);
	}

}
