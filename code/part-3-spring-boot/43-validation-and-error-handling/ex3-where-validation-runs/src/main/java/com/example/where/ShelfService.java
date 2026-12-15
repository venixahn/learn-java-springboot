package com.example.where;

import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Size;

// @Validated on a bean: Spring wraps it in a proxy (like @Transactional, lesson 42)
// that checks the constraints on method parameters before each call.
// A failure throws jakarta.validation.ConstraintViolationException.
@Service
@Validated
public class ShelfService {

	public String label(@Size(max = 5) String code) {
		return "shelf " + code;
	}

}
