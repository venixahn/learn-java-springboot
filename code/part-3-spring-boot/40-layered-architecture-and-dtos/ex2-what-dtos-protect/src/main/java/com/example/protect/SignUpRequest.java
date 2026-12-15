package com.example.protect;

// Request DTO: the only two things a client may send when signing up.
public record SignUpRequest(String username, String password) {
}
