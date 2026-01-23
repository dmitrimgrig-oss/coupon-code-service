package com.example.coupon.core.command;

import java.time.Instant;
import java.util.List;

/**
 * Command to create coupon codes for a campaign.
 */
public record CreateCodesCommand(
    String campaign,
    List<String> codes,
    Integer discountPercent,
    Instant expiresAt
) {
    public CreateCodesCommand {
        if (codes == null || codes.isEmpty()) {
            throw new IllegalArgumentException("At least one code is required");
        }
        if (discountPercent == null || discountPercent < 1 || discountPercent > 100) {
            throw new IllegalArgumentException("Discount percent must be between 1 and 100");
        }
    }
}
