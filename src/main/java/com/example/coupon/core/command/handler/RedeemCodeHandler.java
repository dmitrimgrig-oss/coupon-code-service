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
        CouponCode couponCode = CouponCode.of(command.code());
        log.info("Redeeming coupon {} for user {}", couponCode.value(), command.userId());

        Optional<Coupon> couponOpt = stateStore.findByCode(couponCode);
        if (couponOpt.isEmpty()) {
            log.debug("Coupon {} not found", couponCode.value());
            return RedemptionResult.notFound(couponCode.value());
        }

        Coupon coupon = couponOpt.get();

        if (coupon.isExpired()) {
            log.debug("Coupon {} expired at {}", couponCode.value(), coupon.getExpiresAt());
            return RedemptionResult.expired(couponCode.value());
        }

        if (coupon.isRedeemed()) {
            log.debug("Coupon {} already redeemed", couponCode.value());
            return RedemptionResult.alreadyRedeemed(couponCode.value());
        }

        FraudCheckResult fraudResult;
        try {
            fraudResult = fraudDetection.check(couponCode.value(), command.userId());
        } catch (FraudDetectionPort.FraudServiceUnavailableException e) {
            log.warn("Fraud service unavailable for coupon {}", couponCode.value());
            return RedemptionResult.fraudCheckUnavailable(couponCode.value());
        }

        if (!fraudResult.approved()) {
            log.warn("Fraud detected for coupon {} and user {}", couponCode.value(), command.userId());
            return RedemptionResult.fraudDetected(couponCode.value());
        }

        boolean redeemed = stateStore.markAsRedeemed(couponCode, command.userId());
        if (!redeemed) {
            log.debug("Concurrent redemption detected for coupon {}", couponCode.value());
            return RedemptionResult.alreadyRedeemed(couponCode.value());
        }

        eventPublisher.publish(CodeRedeemedEvent.from(
                couponCode.value(),
                command.userId(),
                coupon.getDiscountPercent(),
                Instant.now()
        ));

        return RedemptionResult.success(coupon);
    }
}
