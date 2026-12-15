package com.example.config;

// A plain record: no Spring annotation. ProxiedConfig turns it into a bean.
public record LibraryCard(String holder, String issued) {
}
