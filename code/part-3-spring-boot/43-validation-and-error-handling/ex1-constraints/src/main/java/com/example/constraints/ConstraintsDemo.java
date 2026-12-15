package com.example.constraints;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

// Calls the Validator directly, the same one Spring MVC uses for @Valid.
@Component
public class ConstraintsDemo implements CommandLineRunner {

	private final Validator validator;

	public ConstraintsDemo(Validator validator) {
		this.validator = validator;
	}

	@Override
	public void run(String... args) {
		System.out.println("validator: " + validator.getClass().getName());

		System.out.println("-- @NotNull vs @NotEmpty vs @NotBlank");
		for (String value : new String[] { null, "", "   ", "Dune" }) {
			Set<String> failed = validator.validate(Blanks.allSetTo(value)).stream()
					.map(v -> v.getPropertyPath().toString())
					.collect(Collectors.toCollection(TreeSet::new));
			String shown = value == null ? "null" : "\"" + value + "\"";
			System.out.printf("%-7s fails: %s%n", shown, failed);
		}

		System.out.println("-- a valid edition");
		Edition good = new Edition("Effective Java", "9780134685991", 412, new BigDecimal("45.99"),
				LocalDate.of(2018, 1, 6), "sales@example.com", 5000, List.of("java", "classic"),
				new Edition.Publisher("Addison-Wesley", "US"));
		print(validator.validate(good));

		System.out.println("-- only the required fields, everything else null");
		Edition sparse = new Edition("Dune", null, 1, BigDecimal.ZERO, null, null, null, null,
				new Edition.Publisher("Chilton", null));
		print(validator.validate(sparse));

		System.out.println("-- a bad edition");
		Edition bad = new Edition("X", "978-0134685991", 0, new BigDecimal("1000.00"),
				LocalDate.of(2999, 1, 1), "not-an-email", -3, List.of("java", " ", "a", "b"),
				new Edition.Publisher("", "USA"));
		print(validator.validate(bad));
	}

	private static void print(Set<? extends ConstraintViolation<?>> violations) {
		if (violations.isEmpty()) {
			System.out.println("   no violations");
		}
		violations.stream()
				.sorted(Comparator.comparing((ConstraintViolation<?> v) -> v.getPropertyPath().toString())
						.thenComparing(ConstraintViolation::getMessage))
				.forEach(v -> System.out.printf("   %-24s %-40s (was %s)%n",
						v.getPropertyPath(), v.getMessage(), v.getInvalidValue()));
	}

}
