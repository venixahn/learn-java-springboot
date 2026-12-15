package com.example.value;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

// The same Environment holds our files, the JVM's system properties and the
// operating system's environment variables, so @Value can read all of them.
@Component
public class Report implements CommandLineRunner {

	private final Greeter greeter;
	private final Environment environment;

	@Value("${spring.application.name}")
	private String appName;

	@Value("${java.version}")
	private String javaVersion;

	@Value("${greeting.signature:(no signature set)}")
	private String signature;

	@Value("app ${spring.application.name} on Java ${java.version}")
	private String combined;

	public Report(Greeter greeter, Environment environment) {
		this.greeter = greeter;
		this.environment = environment;
	}

	@Override
	public void run(String... args) {
		System.out.println("appName   = " + appName);
		System.out.println("java      = " + javaVersion);
		System.out.println("signature = " + signature);
		System.out.println("combined  = " + combined);
		System.out.println("getProperty(\"greeting.text\") = " + environment.getProperty("greeting.text"));
		System.out.println("getProperty(\"greeting.repeat\") = " + environment.getProperty("greeting.repeat"));
		System.out.println("getProperty(\"greeting.repeat\", Integer.class, 1) = "
				+ environment.getProperty("greeting.repeat", Integer.class, 1));
		greeter.greetAll();
	}

}
