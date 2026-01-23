package com.example.coupon.core.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Event emitted when a coupon code is redeemed.
 */
public record CodeRedeemedEvent(
    UUID eventId,
    String code,
    String userId,
    Integer discountPercent,
    Instant redeemedAt,
    Instant eventTimestamp
) {
    
    public static CodeRedeemedEvent from(String code, String userId, Integer discountPercent, Instant redeemedAt) {
        return new CodeRedeemedEvent(
            UUID.randomUUID(),
            code,
            userId,
            discountPercent,
            redeemedAt,
            Instant.now()
        );
    }
}
