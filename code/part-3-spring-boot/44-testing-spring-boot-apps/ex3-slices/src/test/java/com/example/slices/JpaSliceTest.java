package com.example.slices;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.ApplicationContext;

@DataJpaTest
class JpaSliceTest {

	@Autowired
	ApplicationContext context;

	@Test
	void report() {
		BeanReport.print("@DataJpaTest", context);
	}

}
