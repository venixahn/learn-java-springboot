package com.example.where;

import jakarta.validation.constraints.NotBlank;

public record NewBook(@NotBlank String title) {
}
