package com.example.logging.service;

public record Order(int id, String item, int quantity, double unitPrice) {
    public double total() {
        return quantity * unitPrice;
    }
}
