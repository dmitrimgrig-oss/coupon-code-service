package com.example.coupon.core.port.left;

import com.example.coupon.core.command.RedeemCodeCommand;
import com.example.coupon.core.model.RedemptionResult;

/**
 * Driving port for redeeming a coupon code.
 */
public interface RedeemCodeUseCase {
    
    /**
     * Attempts to redeem a coupon code.
     *
     * @param command the redemption command
     * @return the result of the redemption attempt
     */
    RedemptionResult execute(RedeemCodeCommand command);
}
