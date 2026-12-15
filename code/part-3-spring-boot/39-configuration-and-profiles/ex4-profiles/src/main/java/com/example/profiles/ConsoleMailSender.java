package com.example.profiles;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// A bean only when the "prod" profile is NOT active: no real mail outside production.
@Component
@Profile("!prod")
public class ConsoleMailSender implements MailSender {

	@Override
	public void send(String to, String text) {
		System.out.println("[console mail to " + to + "] " + text);
	}

}
