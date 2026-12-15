package com.example.scopes;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

// A singleton that needs prototypes. The constructor runs only once, so the directly
// injected cart is created once too. ObjectProvider asks the container again on each call.
@Component
public class Checkout {

	final ShoppingCart injectedOnce;
	final ObjectProvider<ShoppingCart> carts;

	public Checkout(ShoppingCart injectedOnce, ObjectProvider<ShoppingCart> carts) {
		this.injectedOnce = injectedOnce;
		this.carts = carts;
	}

	ShoppingCart newCart() {
		return carts.getObject();
	}

}
