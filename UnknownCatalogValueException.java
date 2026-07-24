package com.qanycom.contractdrift.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record QuoteRequest(
        @NotBlank @Size(max = 64) String customerId,
        @NotBlank String country,
        String couponCode,
        @NotEmpty @Size(max = 5) List<@Valid QuoteItemRequest> items
) {
}
