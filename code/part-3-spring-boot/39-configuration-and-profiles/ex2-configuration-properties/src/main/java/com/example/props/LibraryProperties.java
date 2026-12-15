package com.example.props;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

// Every library.* setting, bound into one record through its constructor.
// Nested keys (library.contact.email) become a nested record,
// a YAML list becomes a List, and a YAML map becomes a Map.
@ConfigurationProperties("library")
public record LibraryProperties(
		String name,
		List<DayOfWeek> openDays,
		Duration loanPeriod,
		DataSize maxUpload,
		Contact contact,
		Map<String, BigDecimal> fees,
		@DefaultValue("5") int maxLoans) {

	public record Contact(String email, String phone) {
	}

}
