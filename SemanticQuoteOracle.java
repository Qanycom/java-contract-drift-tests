package com.qanycom.contractdrift.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qanycom.contractdrift.api.QuoteItemRequest;
import com.qanycom.contractdrift.api.QuoteItemResponse;
import com.qanycom.contractdrift.api.QuoteRequest;
import com.qanycom.contractdrift.api.QuoteResponse;
import com.qanycom.contractdrift.domain.QuoteEntity;
import com.qanycom.contractdrift.repository.QuoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class QuoteService {
    private static final Map<String, Integer> PRICE_CATALOG = Map.of(
            "VOLLEYBALL-PRO", 4599,
            "HEADPHONES-X", 8999,
            "LAPTOP-STAND", 3299,
            "USB-C-HUB", 5199
    );

    private static final Map<String, CountryRule> COUNTRY_RULES = Map.of(
            "UA", new CountryRule("UAH", new BigDecimal("0.20")),
            "US", new CountryRule("USD", new BigDecimal("0.07")),
            "DE", new CountryRule("EUR", new BigDecimal("0.19"))
    );

    private static final Map<String, BigDecimal> COUPONS = Map.of(
            "SAVE10", new BigDecimal("0.10"),
            "EDGE99", new BigDecimal("0.99")
    );

    private final QuoteRepository quoteRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public QuoteService(QuoteRepository quoteRepository, ObjectMapper objectMapper) {
        this.quoteRepository = quoteRepository;
        this.objectMapper = objectMapper;
        this.clock = Clock.systemUTC();
    }

    @Transactional
    public QuoteResponse createQuote(QuoteRequest request) {
        CountryRule countryRule = COUNTRY_RULES.get(request.country());
        if (countryRule == null) {
            throw new UnknownCatalogValueException("Unsupported country: " + request.country());
        }

        BigDecimal discountRate = discountRate(request.couponCode());
        List<QuoteItemResponse> items = request.items().stream()
                .map(this::priceItem)
                .toList();

        int subtotal = items.stream().mapToInt(QuoteItemResponse::lineTotalCents).sum();
        int discount = percentageOf(subtotal, discountRate);
        int taxableAmount = subtotal - discount;
        int tax = percentageOf(taxableAmount, countryRule.taxRate());
        int total = taxableAmount + tax;

        UUID quoteId = UUID.randomUUID();
        String fingerprint = fingerprint(request);
        Instant expiresAt = Instant.now(clock).plus(15, ChronoUnit.MINUTES);

        QuoteEntity entity = new QuoteEntity(
                quoteId,
                fingerprint,
                countryRule.currency(),
                subtotal,
                discount,
                tax,
                total,
                items.size(),
                expiresAt
        );
        quoteRepository.saveAndFlush(entity);

        return new QuoteResponse(
                quoteId,
                fingerprint,
                countryRule.currency(),
                subtotal,
                discount,
                tax,
                total,
                expiresAt,
                items
        );
    }

    private QuoteItemResponse priceItem(QuoteItemRequest request) {
        Integer unitPrice = PRICE_CATALOG.get(request.sku());
        if (unitPrice == null) {
            throw new UnknownCatalogValueException("Unknown SKU: " + request.sku());
        }
        return new QuoteItemResponse(
                request.sku(),
                unitPrice,
                request.quantity(),
                Math.multiplyExact(unitPrice, request.quantity())
        );
    }

    private BigDecimal discountRate(String couponCode) {
        if (couponCode == null || couponCode.isBlank()) {
            return BigDecimal.ZERO;
        }
        BigDecimal rate = COUPONS.get(couponCode);
        if (rate == null) {
            throw new UnknownCatalogValueException("Unknown coupon: " + couponCode);
        }
        return rate;
    }

    private int percentageOf(int amountCents, BigDecimal rate) {
        return BigDecimal.valueOf(amountCents)
                .multiply(rate)
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact();
    }

    private String fingerprint(QuoteRequest request) {
        try {
            Map<String, Object> canonical = new LinkedHashMap<>();
            canonical.put("customerId", request.customerId());
            canonical.put("country", request.country());
            canonical.put("couponCode", request.couponCode() == null ? "" : request.couponCode());
            canonical.put("items", request.items());
            byte[] json = objectMapper.writeValueAsBytes(canonical);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(json);
            return HexFormat.of().formatHex(digest);
        } catch (JsonProcessingException | NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Cannot create request fingerprint", exception);
        }
    }

    private record CountryRule(String currency, BigDecimal taxRate) {
    }
}
