package com.example.coupon.core.command.handler;

import com.example.coupon.core.command.RedeemCodeCommand;
import com.example.coupon.core.event.CodeRedeemedEvent;
import com.example.coupon.core.model.Coupon;
import com.example.coupon.core.model.CouponCode;
import com.example.coupon.core.model.FraudCheckResult;
import com.example.coupon.core.model.RedemptionResult;
import com.example.coupon.core.port.right.CouponStateStore;
import com.example.coupon.core.port.right.EventPublisher;
import com.example.coupon.core.port.right.FraudDetectionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedeemCodeHandlerTest {
    
    @Mock
    private CouponStateStore stateStore;
    
    @Mock
    private EventPublisher eventPublisher;
    
    @Mock
    private FraudDetectionPort fraudDetection;
    
    private RedeemCodeHandler handler;
    
    @BeforeEach
    void setUp() {
        handler = new RedeemCodeHandler(stateStore, eventPublisher, fraudDetection);
    }
    
    @Test
    void shouldRedeemValidCode() {
        // Given
        String code = "VALID-CODE";
        String userId = "user-123";
        Instant expiresAt = Instant.now().plus(30, ChronoUnit.DAYS);
        
        Coupon coupon = Coupon.create(CouponCode.of(code), "Summer Sale", 20, expiresAt);
        
        when(stateStore.findByCode(any(CouponCode.class))).thenReturn(Optional.of(coupon));
        when(stateStore.markAsRedeemed(any(), anyString())).thenReturn(true);
        when(fraudDetection.check(anyString(), anyString())).thenReturn(FraudCheckResult.approve());
        
        // When
        RedemptionResult result = handler.execute(new RedeemCodeCommand(code, userId));
        
        // Then
        assertThat(result.status()).isEqualTo(RedemptionResult.Status.SUCCESS);
        assertThat(result.discountPercent()).isEqualTo(20);
        verify(eventPublisher).publish(any(CodeRedeemedEvent.class));
    }
    
    @Test
    void shouldReturnNotFoundForNonExistentCode() {
        // Given
        when(stateStore.findByCode(any(CouponCode.class))).thenReturn(Optional.empty());
        
        // When
        RedemptionResult result = handler.execute(new RedeemCodeCommand("UNKNOWN", "user-123"));
        
        // Then
        assertThat(result.status()).isEqualTo(RedemptionResult.Status.NOT_FOUND);
        verify(eventPublisher, never()).publish(any(CodeRedeemedEvent.class));
    }
    
    @Test
    void shouldRejectAlreadyRedeemedCode() {
        // Given
        String code = "USED-CODE";
        Coupon coupon = Coupon.create(CouponCode.of(code), "Test", 20, Instant.now().plus(30, ChronoUnit.DAYS));
        coupon.redeem("other-user");
        
        when(stateStore.findByCode(any())).thenReturn(Optional.of(coupon));
        
        // When
        RedemptionResult result = handler.execute(new RedeemCodeCommand(code, "user-123"));
        
        // Then
        assertThat(result.status()).isEqualTo(RedemptionResult.Status.ALREADY_REDEEMED);
        verify(eventPublisher, never()).publish(any(CodeRedeemedEvent.class));
    }
    
    @Test
    void shouldRejectWhenExpirationIsInThePast() {
        // Given
        String code = "EXPIRED-CODE";
        Instant expiredAt = Instant.now().minus(1, ChronoUnit.DAYS);
        
        Coupon coupon = Coupon.create(CouponCode.of(code), "Old Sale", 15, expiredAt);
        
        when(stateStore.findByCode(any())).thenReturn(Optional.of(coupon));
        
        // When
        RedemptionResult result = handler.execute(new RedeemCodeCommand(code, "user-123"));
        
        // Then
        assertThat(result.status()).isEqualTo(RedemptionResult.Status.EXPIRED);
    }
    
    @Test
    void shouldSucceedWhenExpirationIsInTheFuture() {
        // Given
        String code = "FUTURE-CODE";
        Instant expiresInFuture = Instant.now().plus(30, ChronoUnit.DAYS);
        
        Coupon coupon = Coupon.create(CouponCode.of(code), "Future Sale", 25, expiresInFuture);
        
        when(stateStore.findByCode(any())).thenReturn(Optional.of(coupon));
        when(stateStore.markAsRedeemed(any(), anyString())).thenReturn(true);
        when(fraudDetection.check(anyString(), anyString())).thenReturn(FraudCheckResult.approve());
        
        // When
        RedemptionResult result = handler.execute(new RedeemCodeCommand(code, "user-123"));
        
        // Then
        assertThat(result.status()).isEqualTo(RedemptionResult.Status.SUCCESS);
    }
    
    @Test
    void shouldRejectWhenFraudDetected() {
        // Given
        String code = "FRAUD-CODE";
        Coupon coupon = Coupon.create(CouponCode.of(code), "Test", 10, Instant.now().plus(30, ChronoUnit.DAYS));
        
        when(stateStore.findByCode(any())).thenReturn(Optional.of(coupon));
        when(fraudDetection.check(anyString(), anyString()))
            .thenReturn(FraudCheckResult.reject("Suspicious activity", 85));
        
        // When
        RedemptionResult result = handler.execute(new RedeemCodeCommand(code, "user-123"));
        
        // Then
        assertThat(result.status()).isEqualTo(RedemptionResult.Status.FRAUD_DETECTED);
    }
    
    @Test
    void shouldHandleFraudServiceUnavailable() {
        // Given
        String code = "TEST-CODE";
        Coupon coupon = Coupon.create(CouponCode.of(code), "Test", 10, Instant.now().plus(30, ChronoUnit.DAYS));
        
        when(stateStore.findByCode(any())).thenReturn(Optional.of(coupon));
        when(fraudDetection.check(anyString(), anyString()))
            .thenThrow(new FraudDetectionPort.FraudServiceUnavailableException("Service down"));
        
        // When
        RedemptionResult result = handler.execute(new RedeemCodeCommand(code, "user-123"));
        
        // Then
        assertThat(result.status()).isEqualTo(RedemptionResult.Status.FRAUD_CHECK_UNAVAILABLE);
    }
    
    @Test
    void shouldPreventDoubleRedemption() {
        // Given
        String code = "RACE-CONDITION";
        Coupon coupon = Coupon.create(CouponCode.of(code), "Test", 10, Instant.now().plus(30, ChronoUnit.DAYS));
        
        when(stateStore.findByCode(any())).thenReturn(Optional.of(coupon));
        when(fraudDetection.check(anyString(), anyString())).thenReturn(FraudCheckResult.approve());
        
        when(stateStore.markAsRedeemed(any(), eq("user-1"))).thenReturn(true);
        when(stateStore.markAsRedeemed(any(), eq("user-2"))).thenReturn(false);
        
        // When
        RedemptionResult result1 = handler.execute(new RedeemCodeCommand(code, "user-1"));
        RedemptionResult result2 = handler.execute(new RedeemCodeCommand(code, "user-2"));
        
        // Then
        assertThat(result1.status()).isEqualTo(RedemptionResult.Status.SUCCESS);
        assertThat(result2.status()).isEqualTo(RedemptionResult.Status.ALREADY_REDEEMED);
        
        // Event should only be published once
        verify(eventPublisher, times(1)).publish(any(CodeRedeemedEvent.class));
    }
}
