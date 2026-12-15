package com.example.props;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PropsApp {

	public static void main(String[] args) {
		SpringApplication.run(PropsApp.class, args);
	}

}
