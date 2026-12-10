package com.example.shop.cart;

import com.example.shop.model.Product;

// Package-private record: an implementation detail of Cart.
record CartLine(Product product, int quantity) {
    long subtotalCents() {
        return product.priceCents() * quantity;
    }
}
