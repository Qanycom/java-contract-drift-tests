package com.qanycom.contractdrift.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record QuoteItemRequest(
        @NotBlank String sku,
        @Min(1) @Max(99) int quantity
) {
}
