package com.example.coupon.core.port.right;

import com.example.coupon.core.model.FraudCheckResult;

/**
 * Driven port for the fraud detection service.
 * This is an external service that may be slow or unavailable.
 */
public interface FraudDetectionPort {
    
    /**
     * Checks if a redemption attempt is fraudulent.
     *
     * @param code the coupon code being redeemed
     * @param userId the user attempting redemption
     * @return the fraud check result
     * @throws FraudServiceUnavailableException if the service is unavailable
     */
    FraudCheckResult check(String code, String userId);
    
    class FraudServiceUnavailableException extends RuntimeException {
        public FraudServiceUnavailableException(String message) {
            super(message);
        }
        
        public FraudServiceUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
