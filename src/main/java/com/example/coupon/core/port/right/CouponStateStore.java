package com.example.coupon.core.port.right;

import com.example.coupon.core.model.Coupon;
import com.example.coupon.core.model.CouponCode;

import java.util.List;
import java.util.Optional;

/**
 * Driven port for the coupon state store (Redis).
 * This is the source of truth for the command side.
 */
public interface CouponStateStore {
    
    /**
     * Saves a coupon to the state store.
     */
    void save(Coupon coupon);
    
    /**
     * Saves multiple coupons to the state store.
     */
    void saveAll(List<Coupon> coupons);
    
    /**
     * Finds a coupon by its code.
     */
    Optional<Coupon> findByCode(CouponCode code);
    
    /**
     * Atomically marks a coupon as redeemed.
     * Returns true if the coupon was successfully marked (wasn't already redeemed).
     * Returns false if the coupon was already redeemed.
     */
    boolean markAsRedeemed(CouponCode code, String userId);
    
    /**
     * Checks if a code exists in the state store.
     */
    boolean exists(CouponCode code);
}
