package com.example.coupon.core.model;

/**
 * Result from the fraud detection service.
 */
public record FraudCheckResult(
    boolean approved,
    String reason,
    int riskScore
) {
    
    public static FraudCheckResult approve() {
        return new FraudCheckResult(true, null, 0);
    }
    
    public static FraudCheckResult reject(String reason, int riskScore) {
        return new FraudCheckResult(false, reason, riskScore);
    }
}
