package com.qanycom.contractdrift.api;

public record QuoteItemResponse(
        String sku,
        int unitPriceCents,
        int quantity,
        int lineTotalCents
) {
}
