package com.example.coupon.core.command.handler;

import com.example.coupon.core.command.RedeemCodeCommand;
import com.example.coupon.core.event.CodeRedeemedEvent;
import com.example.coupon.core.model.Coupon;
import com.example.coupon.core.model.CouponCode;
import com.example.coupon.core.model.FraudCheckResult;
import com.example.coupon.core.model.RedemptionResult;
import com.example.coupon.core.port.left.RedeemCodeUseCase;
import com.example.coupon.core.port.right.CouponStateStore;
import com.example.coupon.core.port.right.EventPublisher;
import com.example.coupon.core.port.right.FraudDetectionPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

/**
 * Command handler for redeeming promo codes.
 */
@Service
public class RedeemCodeHandler implements RedeemCodeUseCase {
    
    private static final Logger log = LoggerFactory.getLogger(RedeemCodeHandler.class);
    
    private final CouponStateStore stateStore;
    private final EventPublisher eventPublisher;
    private final FraudDetectionPort fraudDetection;
    
    public RedeemCodeHandler(CouponStateStore stateStore,
                             EventPublisher eventPublisher,
                             FraudDetectionPort fraudDetection) {
        this.stateStore = stateStore;
        this.eventPublisher = eventPublisher;
        this.fraudDetection = fraudDetection;
    }
    
    @Override
    public RedemptionResult execute(RedeemCodeCommand command) {
        log.info("Processing redemption for code: {} by user: {}", command.code(), command.userId());

        CouponCode couponCode = CouponCode.of(command.code());

        // Lookup coupon
        Optional<Coupon> couponOpt = stateStore.findByCode(couponCode);
        if (couponOpt.isEmpty()) {
            return RedemptionResult.notFound(command.code());
        }

        Coupon coupon = couponOpt.get();

        // Check expiration
        if (coupon.isExpired()) {
            return RedemptionResult.expired(couponCode.toString());
        }

        // Check if already redeemed
        if (coupon.isRedeemed()) {
            return RedemptionResult.alreadyRedeemed(couponCode.toString());
        }

        // Check for fraud
        FraudCheckResult fraudResult;
        try {
            fraudResult = fraudDetection.check(couponCode.toString(), command.userId());
        } catch (FraudDetectionPort.FraudServiceUnavailableException e) {
            return RedemptionResult.fraudCheckUnavailable(couponCode.toString());
        }

        if (!fraudResult.approved()) {
            return RedemptionResult.fraudDetected(couponCode.toString());
        }

        // Attempt atomic redemption in state store
        boolean redeemed = stateStore.markAsRedeemed(couponCode, command.userId());
        if (!redeemed) {
            // Another user redeemed it first (race condition)
            return RedemptionResult.alreadyRedeemed(couponCode.toString());
        }

        // Publish event on success
        eventPublisher.publish(CodeRedeemedEvent.from(
                couponCode.toString(),
                command.userId(),
                coupon.getDiscountPercent(),
                Instant.now()
        ));

        return RedemptionResult.success(coupon);
    }
}
