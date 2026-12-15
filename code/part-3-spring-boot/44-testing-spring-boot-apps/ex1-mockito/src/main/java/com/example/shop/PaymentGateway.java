package com.example.shop;

public interface PaymentGateway {

	// Returns a receipt id, or throws PaymentDeclinedException.
	String charge(String customer, int cents);

}
