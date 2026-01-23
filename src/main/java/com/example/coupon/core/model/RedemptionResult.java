package com.example.coupon.core.model;

/**
 * Result of a coupon redemption attempt.
 */
public record RedemptionResult(
    String code,
    Status status,
    String message,
    Integer discountPercent
) {
    
    public enum Status {
        SUCCESS,
        ALREADY_REDEEMED,
        EXPIRED,
        NOT_FOUND,
        FRAUD_DETECTED,
        FRAUD_CHECK_UNAVAILABLE
    }
    
    public static RedemptionResult success(Coupon coupon) {
        return new RedemptionResult(
            coupon.getCode().value(),
            Status.SUCCESS,
            "Coupon redeemed successfully",
            coupon.getDiscountPercent()
        );
    }
    
    public static RedemptionResult alreadyRedeemed(String code) {
        return new RedemptionResult(code, Status.ALREADY_REDEEMED, "Coupon has already been redeemed", null);
    }
    
    public static RedemptionResult expired(String code) {
        return new RedemptionResult(code, Status.EXPIRED, "Coupon has expired", null);
    }
    
    public static RedemptionResult notFound(String code) {
        return new RedemptionResult(code, Status.NOT_FOUND, "Coupon not found", null);
    }
    
    public static RedemptionResult fraudDetected(String code) {
        return new RedemptionResult(code, Status.FRAUD_DETECTED, "Redemption blocked by fraud detection", null);
    }
    
    public static RedemptionResult fraudCheckUnavailable(String code) {
        return new RedemptionResult(code, Status.FRAUD_CHECK_UNAVAILABLE, "Fraud check service unavailable", null);
    }
}
