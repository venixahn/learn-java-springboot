package com.example.shop;

public interface Inventory {

	int stock(String isbn);

	void take(String isbn, int quantity);

}
