package com.example.profiles;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// A bean only when the "prod" profile is active. mail.host is set in application-prod.properties.
@Component
@Profile("prod")
public class SmtpMailSender implements MailSender {

	private final String host;

	public SmtpMailSender(@Value("${mail.host}") String host) {
		this.host = host;
	}

	@Override
	public void send(String to, String text) {
		System.out.println("[would connect to " + host + ":587 and send to " + to + "] " + text);
	}

}
