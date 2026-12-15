package com.example.scopes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class ScopesApp {

	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(ScopesApp.class, args);

		System.out.println("1) singleton: every getBean returns the same object");
		Catalog c1 = context.getBean(Catalog.class);
		Catalog c2 = context.getBean(Catalog.class);
		System.out.println("  " + c1 + " and " + c2 + ", same? " + (c1 == c2));

		System.out.println("2) prototype: every getBean creates a new object");
		ShoppingCart a = context.getBean(ShoppingCart.class);
		ShoppingCart b = context.getBean(ShoppingCart.class);
		a.items.add("Clean Code");
		System.out.println("  " + a + " and " + b + ", same? " + (a == b));

		System.out.println("3) a prototype injected into a singleton is created only once");
		Checkout checkout = context.getBean(Checkout.class);
		System.out.println("  injected cart: " + checkout.injectedOnce
				+ ", asked again: " + context.getBean(Checkout.class).injectedOnce);

		System.out.println("4) ObjectProvider gets a fresh one on each call");
		System.out.println("  " + checkout.newCart() + ", " + checkout.newCart());

		System.out.println("instances created: Catalog=" + Catalog.created + ", ShoppingCart=" + ShoppingCart.created);
		context.close();
	}

}
