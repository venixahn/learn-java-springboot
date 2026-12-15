package com.example.protect;

// Response DTO: the only two things a client gets back.
public record AccountResponse(Long id, String username) {

	public static AccountResponse from(Account account) {
		return new AccountResponse(account.id(), account.username());
	}

}
