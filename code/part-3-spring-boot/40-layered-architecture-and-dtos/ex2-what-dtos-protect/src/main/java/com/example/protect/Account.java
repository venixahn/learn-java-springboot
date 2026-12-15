package com.example.protect;

// Domain object. passwordHash and role are internal: a client must never see the hash,
// and must never choose its own role or id.
public record Account(Long id, String username, String passwordHash, String role) {
}
