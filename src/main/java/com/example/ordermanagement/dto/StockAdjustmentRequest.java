package com.example.ordermanagement.dto;

import jakarta.validation.constraints.NotNull;

public record StockAdjustmentRequest(
        @NotNull Integer quantityChange
) {
}
