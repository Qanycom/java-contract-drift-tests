package com.qanycom.contractdrift.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quotes")
public class QuoteEntity {
    @Id
    private UUID id;

    @Column(nullable = false, length = 64)
    private String requestFingerprint;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private int subtotalCents;

    @Column(nullable = false)
    private int discountCents;

    @Column(nullable = false)
    private int taxCents;

    @Column(nullable = false)
    private int totalCents;

    @Column(nullable = false)
    private int itemCount;

    @Column(nullable = false)
    private Instant expiresAt;

    protected QuoteEntity() {
    }

    public QuoteEntity(
            UUID id,
            String requestFingerprint,
            String currency,
            int subtotalCents,
            int discountCents,
            int taxCents,
            int totalCents,
            int itemCount,
            Instant expiresAt
    ) {
        this.id = id;
        this.requestFingerprint = requestFingerprint;
        this.currency = currency;
        this.subtotalCents = subtotalCents;
        this.discountCents = discountCents;
        this.taxCents = taxCents;
        this.totalCents = totalCents;
        this.itemCount = itemCount;
        this.expiresAt = expiresAt;
    }

    public UUID getId() {
        return id;
    }

    public String getRequestFingerprint() {
        return requestFingerprint;
    }

    public String getCurrency() {
        return currency;
    }

    public int getSubtotalCents() {
        return subtotalCents;
    }

    public int getDiscountCents() {
        return discountCents;
    }

    public int getTaxCents() {
        return taxCents;
    }

    public int getTotalCents() {
        return totalCents;
    }

    public int getItemCount() {
        return itemCount;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
