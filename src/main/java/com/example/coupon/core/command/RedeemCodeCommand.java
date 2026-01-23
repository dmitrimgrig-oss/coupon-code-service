package com.example.coupon.core.command;

/**
 * Command to redeem a coupon code.
 */
public record RedeemCodeCommand(
    String code,
    String userId
) {
    public RedeemCodeCommand {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Code is required");
        }
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID is required");
        }
    }
}
