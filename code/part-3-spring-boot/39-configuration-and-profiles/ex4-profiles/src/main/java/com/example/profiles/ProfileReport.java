package com.example.profiles;

import java.util.Arrays;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class ProfileReport implements CommandLineRunner {

	private final Environment environment;
	private final MailSender mailSender;

	public ProfileReport(Environment environment, MailSender mailSender) {
		this.environment = environment;
		this.mailSender = mailSender;
	}

	@Override
	public void run(String... args) {
		System.out.println("active profiles: " + Arrays.toString(environment.getActiveProfiles()));
		System.out.println("greeting=" + environment.getProperty("shop.greeting")
				+ ", currency=" + environment.getProperty("shop.currency")
				+ ", debug-prices=" + environment.getProperty("shop.debug-prices"));
		System.out.println("mail sender: " + mailSender.getClass().getSimpleName());
		mailSender.send("ada@example.com", "your order has shipped");
	}

}
