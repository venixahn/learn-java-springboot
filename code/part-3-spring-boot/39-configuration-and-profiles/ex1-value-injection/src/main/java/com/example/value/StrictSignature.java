package com.example.value;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// Only created when the "strict" profile is active. Its placeholder has no default,
// so if greeting.signature is set nowhere, the application refuses to start.
@Component
@Profile("strict")
public class StrictSignature {

	public StrictSignature(@Value("${greeting.signature}") String signature) {
		System.out.println("strict signature: " + signature);
	}

}
