package com.example.coupon.adapter.left.rest.dto;

import com.example.coupon.core.model.RedemptionResult;

public record RedemptionResponse(
    String code,
    String status,
    String message,
    Integer discountPercent
) {
    public static RedemptionResponse from(RedemptionResult result) {
        return new RedemptionResponse(
            result.code(),
            result.status().name(),
            result.message(),
            result.discountPercent()
        );
    }
}
