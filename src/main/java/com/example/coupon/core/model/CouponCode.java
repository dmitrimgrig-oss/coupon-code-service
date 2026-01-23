package com.example.coupon.core.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Value object representing a coupon code.
 * Codes must be alphanumeric with optional dashes, 5-20 characters.
 */
public record CouponCode(String value) {
    
    private static final Pattern VALID_CODE_PATTERN = Pattern.compile("^[A-Z0-9\\-]{5,20}$");
    
    public CouponCode {
        Objects.requireNonNull(value, "Coupon code cannot be null");
        String normalized = value.toUpperCase().trim();
        if (!VALID_CODE_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                "Invalid coupon code format: must be 5-20 alphanumeric characters or dashes"
            );
        }
        value = normalized;
    }
    
    public static CouponCode of(String value) {
        return new CouponCode(value);
    }
    
    @Override
    public String toString() {
        return value;
    }
}
