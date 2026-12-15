package com.example.scopes;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

// Prototype scope: a brand-new instance every time one is requested from the container.
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)   // the constant is the string "prototype"
public class ShoppingCart {

	static final AtomicInteger created = new AtomicInteger();
	final int number = created.incrementAndGet();
	final List<String> items = new ArrayList<>();

	@Override
	public String toString() {
		return "ShoppingCart#" + number + items;
	}

}
