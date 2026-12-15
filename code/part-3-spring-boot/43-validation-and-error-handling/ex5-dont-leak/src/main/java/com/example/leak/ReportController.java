package com.example.leak;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportController {

	// Simulates a failing database call. Real exception messages look like this:
	// they contain host names, user names, SQL, file paths and sometimes passwords.
	@GetMapping("/report")
	public String report() {
		throw new IllegalStateException(
				"cannot connect to jdbc:postgresql://db-internal.example.com:5432/shop as admin/hunter2");
	}

}
