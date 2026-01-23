package com.example.coupon.adapter.right.fraud;

import com.example.coupon.core.model.FraudCheckResult;
import com.example.coupon.core.port.right.FraudDetectionPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Random;

/**
 * Adapter for the external fraud detection service.
 * <p>
 * This simulates a flaky external service that:
 * - Sometimes times out
 * - Sometimes returns errors
 * - Sometimes flags legitimate requests as fraudulent
 *
 */
@Component
public class FraudDetectionAdapter implements FraudDetectionPort {
    
    private static final Logger log = LoggerFactory.getLogger(FraudDetectionAdapter.class);
    private static final Random random = new Random();
    
    // Simulate 10% failure rate
    private static final double FAILURE_RATE = 0.10;
    
    // Simulate 5% fraud detection rate
    private static final double FRAUD_RATE = 0.05;
    
    // Simulate variable latency (50-500ms, occasionally 2-5 seconds)
    private static final int BASE_LATENCY_MS = 50;
    private static final int MAX_ADDITIONAL_LATENCY_MS = 450;
    private static final double SLOW_RESPONSE_RATE = 0.05;
    private static final int SLOW_LATENCY_MS = 3000;
    
    @Override
    public FraudCheckResult check(String code, String userId) {
        log.debug("Checking fraud for code: {} user: {}", code, userId);
        
        // Simulate network latency
        simulateLatency();
        
        // Simulate service failures
        if (random.nextDouble() < FAILURE_RATE) {
            log.warn("Fraud service unavailable (simulated failure)");
            throw new FraudServiceUnavailableException("Fraud detection service is unavailable");
        }
        
        // Simulate fraud detection
        if (random.nextDouble() < FRAUD_RATE) {
            int riskScore = 70 + random.nextInt(30);
            log.info("Fraud detected for user: {} with risk score: {}", userId, riskScore);
            return FraudCheckResult.reject("Suspicious activity detected", riskScore);
        }
        
        log.debug("Fraud check passed for code: {} user: {}", code, userId);
        return FraudCheckResult.approve();
    }
    
    private void simulateLatency() {
        try {
            int latency;
            if (random.nextDouble() < SLOW_RESPONSE_RATE) {
                latency = SLOW_LATENCY_MS + random.nextInt(2000);
                log.warn("Slow fraud service response: {}ms", latency);
            } else {
                latency = BASE_LATENCY_MS + random.nextInt(MAX_ADDITIONAL_LATENCY_MS);
            }
            Thread.sleep(latency);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
