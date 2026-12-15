package com.example.shop;

// The class under test. Its two collaborators are interfaces, passed in through the
// constructor (lesson 34), so a test can hand it Mockito mocks instead of real ones.
public class CheckoutService {

	private final Inventory inventory;
	private final PaymentGateway payments;

	public CheckoutService(Inventory inventory, PaymentGateway payments) {
		this.inventory = inventory;
		this.payments = payments;
	}

	// Rules: no sale without enough stock; take the books only after the payment went through.
	public String buy(String customer, String isbn, int quantity, int unitPriceCents) {
		if (inventory.stock(isbn) < quantity) {
			throw new IllegalStateException("only " + inventory.stock(isbn) + " left of " + isbn);
		}
		String receipt = payments.charge(customer, quantity * unitPriceCents);
		inventory.take(isbn, quantity);
		return receipt;
	}

}
