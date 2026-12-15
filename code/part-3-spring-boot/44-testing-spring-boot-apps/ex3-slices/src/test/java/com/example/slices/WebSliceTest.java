package com.example.slices;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest
class WebSliceTest {

	@Autowired
	ApplicationContext context;

	@MockitoBean
	NoteService service; // without it: NoSuchBeanDefinitionException for NoteService

	@Test
	void report() {
		BeanReport.print("@WebMvcTest", context);
	}

}
