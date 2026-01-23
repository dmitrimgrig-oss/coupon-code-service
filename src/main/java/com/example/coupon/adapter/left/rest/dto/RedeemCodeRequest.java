package com.example.coupon.adapter.left.rest.dto;

import jakarta.validation.constraints.NotBlank;

public record RedeemCodeRequest(
    @NotBlank(message = "User ID is required")
    String userId
) {}
