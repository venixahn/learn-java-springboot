package com.example.protect;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Service;

// The rules: the server picks the id, every new account is a USER, and only a hash
// of the password is kept. (A real app uses a slow password hash such as bcrypt;
// SHA-256 keeps this example short.)
@Service
public class AccountService {

	private final AtomicLong nextId = new AtomicLong(2); // id 1 is the admin

	public Account admin() {
		return new Account(1L, "admin", sha256("correct horse"), "ADMIN");
	}

	public Account signUp(String username, String password) {
		return new Account(nextId.getAndIncrement(), username, sha256(password), "USER");
	}

	private static String sha256(String text) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest, 0, 8);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

}
