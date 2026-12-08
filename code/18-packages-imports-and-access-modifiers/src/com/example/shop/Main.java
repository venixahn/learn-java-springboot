package com.example.shop;

import static com.example.shop.model.Money.format;

import com.example.shop.cart.Cart;
import com.example.shop.model.Product;

// Full example: a tiny shop split into three packages.
//   com.example.shop        Main (this class)
//   com.example.shop.model  Product, Money (public), PriceRules (package-private)
//   com.example.shop.cart   Cart (public), CartLine (package-private)
//
// Main can use only the public types. Importing a package-private one fails
// right at the import (broken version: these two extra import lines):
//     import com.example.shop.cart.CartLine;
//     import com.example.shop.model.PriceRules;
// javac says:
//     src/com/example/shop/Main.java:6: error: CartLine is not public in com.example.shop.cart; cannot be accessed from outside package
//     import com.example.shop.cart.CartLine;
//                                 ^
//     src/com/example/shop/Main.java:7: error: PriceRules is not public in com.example.shop.model; cannot be accessed from outside package
//     import com.example.shop.model.PriceRules;
//                                  ^
public class Main {
    public static void main(String[] args) {
        System.out.println("running " + Main.class.getName());
        System.out.println("Product is " + Product.class.getName());

        Product pen = new Product("pen", 250);
        Product notebook = new Product("notebook", 1_199);
        System.out.println(pen + ", " + notebook);

        Cart cart = new Cart();
        cart.add(pen, 3);
        cart.add(notebook, 2);
        cart.printReceipt();
        System.out.println("statically imported format: " + format(cart.totalCents()));

        try {
            new Product("gold bar", 5_000_000);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
    }
}
