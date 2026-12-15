package com.example.props;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// The properties record is a bean like any other: inject it through the constructor.
@Component
public class LibraryReport implements CommandLineRunner {

	private final LibraryProperties library;

	public LibraryReport(LibraryProperties library) {
		this.library = library;
	}

	@Override
	public void run(String... args) {
		System.out.println(library.name() + " is open on " + library.openDays());
		System.out.println("loan period: " + library.loanPeriod() + " = " + library.loanPeriod().toDays() + " days");
		System.out.println("max upload:  " + library.maxUpload() + " = " + library.maxUpload().toKilobytes() + " KB");
		System.out.println("contact:     " + library.contact());
		System.out.println("fees:        " + library.fees());
		System.out.println("max loans:   " + library.maxLoans());
	}

}
