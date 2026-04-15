package com.example.realtime.api;

import jakarta.validation.constraints.NotBlank;

public record FormulaRequest(
        @NotBlank String id,
        @NotBlank String name,
        @NotBlank String expr
) {
}
