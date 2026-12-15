package com.example.choose;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

// Four ways to receive Notifier beans when three exist.
@Component
public class Alerts {

	final Notifier usual;                // no hint: the @Primary bean
	final Notifier byName;               // @Qualifier with a bean name
	final Notifier urgent;               // @Qualifier with a custom qualifier value
	final List<Notifier> all;            // every Notifier, sorted by @Order
	final Map<String, Notifier> byNames; // every Notifier, keyed by bean name

	public Alerts(Notifier usual,
			@Qualifier("emailNotifier") Notifier byName,
			@Qualifier("urgent") Notifier urgent,
			List<Notifier> all,
			Map<String, Notifier> byNames) {
		this.usual = usual;
		this.byName = byName;
		this.urgent = urgent;
		this.all = all;
		this.byNames = byNames;
	}

}
