package com.example.coupon.core.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Event emitted when a coupon code is created.
 */
public record CodeCreatedEvent(
    UUID eventId,
    String code,
    String campaign,
    Integer discountPercent,
    Instant expiresAt,
    Instant createdAt,
    Instant eventTimestamp
) {
    
    public static CodeCreatedEvent from(UUID couponId, String code, String campaign, 
                                        Integer discountPercent, Instant expiresAt, Instant createdAt) {
        return new CodeCreatedEvent(
            UUID.randomUUID(),
            code,
            campaign,
            discountPercent,
            expiresAt,
            createdAt,
            Instant.now()
        );
    }
}
