package com.qanycom.contractdrift.api;

import com.qanycom.contractdrift.service.QuoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/quotes")
public class QuoteController {
    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    @PostMapping
    public ResponseEntity<Object> createQuote(
            @Valid @RequestBody QuoteRequest request,
            @RequestHeader(name = "X-Contract-Variant", defaultValue = "stable") String contractVariant
    ) {
        QuoteResponse stableResponse = quoteService.createQuote(request);
        Object responseBody = switch (contractVariant) {
            case "breaking-v2" -> breakingVersion(stableResponse);
            case "rounding-bug" -> responseWithRoundingBug(request, stableResponse);
            default -> stableResponse;
        };
        return ResponseEntity.status(HttpStatus.CREATED).body(responseBody);
    }

    private Map<String, Object> breakingVersion(QuoteResponse response) {
        Map<String, Object> changed = new LinkedHashMap<>();
        changed.put("quoteId", response.quoteId());
        changed.put("currency", Map.of("code", response.currency()));
        changed.put("subtotalCents", response.subtotalCents());
        changed.put("discountCents", response.discountCents());
        changed.put("taxCents", response.taxCents());
        changed.put("amountCents", response.totalCents());
        changed.put("expiresAt", response.expiresAt());
        changed.put("items", response.items());
        return changed;
    }

    private QuoteResponse responseWithRoundingBug(QuoteRequest request, QuoteResponse response) {
        boolean trigger = "DE".equals(request.country())
                && "EDGE99".equals(request.couponCode())
                && request.items().stream().anyMatch(item -> item.quantity() >= 2);

        if (!trigger) {
            return response;
        }

        return new QuoteResponse(
                response.quoteId(),
                response.requestFingerprint(),
                response.currency(),
                response.subtotalCents(),
                response.discountCents(),
                response.taxCents(),
                response.totalCents() + 1,
                response.expiresAt(),
                response.items()
        );
    }
}
