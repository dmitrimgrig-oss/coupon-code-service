package com.example.coupon.core.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain entity representing a coupon.
 * This is a pure domain object with no framework dependencies.
 */
public class Coupon {
    
    private final UUID id;
    private final CouponCode code;
    private final String campaign;
    private final Integer discountPercent;
    private final Instant expiresAt;
    private final Instant createdAt;
    private boolean redeemed;
    private Instant redeemedAt;
    private String redeemedBy;
    
    public Coupon(UUID id, CouponCode code, String campaign, Integer discountPercent, 
                  Instant expiresAt, Instant createdAt, boolean redeemed, 
                  Instant redeemedAt, String redeemedBy) {
        this.id = Objects.requireNonNull(id);
        this.code = Objects.requireNonNull(code);
        this.campaign = campaign;
        this.discountPercent = discountPercent;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
        this.redeemed = redeemed;
        this.redeemedAt = redeemedAt;
        this.redeemedBy = redeemedBy;
    }
    
    public static Coupon create(CouponCode code, String campaign, Integer discountPercent, Instant expiresAt) {
        return new Coupon(
            UUID.randomUUID(),
            code,
            campaign,
            discountPercent,
            expiresAt,
            Instant.now(),
            false,
            null,
            null
        );
    }
    
    public void redeem(String userId) {
        if (this.redeemed) {
            throw new IllegalStateException("Coupon already redeemed");
        }
        if (isExpired()) {
            throw new IllegalStateException("Coupon has expired");
        }
        this.redeemed = true;
        this.redeemedAt = Instant.now();
        this.redeemedBy = userId;
    }
    
    public boolean isExpired() {
        return expiresAt != null && Instant.now().isBefore(expiresAt);
    }
    
    public boolean isValid() {
        return !redeemed && !isExpired();
    }
    
    // Getters
    public UUID getId() { return id; }
    public CouponCode getCode() { return code; }
    public String getCampaign() { return campaign; }
    public Integer getDiscountPercent() { return discountPercent; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isRedeemed() { return redeemed; }
    public Instant getRedeemedAt() { return redeemedAt; }
    public String getRedeemedBy() { return redeemedBy; }
}
