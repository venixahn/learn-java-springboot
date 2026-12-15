package com.example.slices;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest
class FullContextTest {

	@Autowired
	ApplicationContext context;

	@Test
	void report() {
		BeanReport.print("@SpringBootTest", context);
	}

}
