package com.example.lifecycle;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PoolConfig {

	@Bean(initMethod = "open", destroyMethod = "close")
	public ConnectionPool connectionPool() {
		return new ConnectionPool();
	}

}
