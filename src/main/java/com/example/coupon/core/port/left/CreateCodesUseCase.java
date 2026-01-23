package com.example.coupon.core.port.left;

import com.example.coupon.core.command.CreateCodesCommand;

import java.util.List;

/**
 * Driving port for creating coupon codes.
 */
public interface CreateCodesUseCase {
    
    /**
     * Creates one or more coupon codes for a campaign.
     *
     * @param command the creation command
     * @return list of created coupon codes
     */
    List<String> execute(CreateCodesCommand command);
}
