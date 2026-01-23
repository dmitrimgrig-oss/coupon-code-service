package com.example.coupon.adapter.left.rest.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public record CreateCodesRequest(
    @NotBlank(message = "Campaign is required")
    String campaign,
    
    @NotEmpty(message = "At least one code is required")
    List<String> codes,
    
    @NotNull(message = "Discount percent is required")
    @Min(value = 1, message = "Discount must be at least 1%")
    @Max(value = 100, message = "Discount cannot exceed 100%")
    Integer discountPercent,

    @Future
    Instant expiresAt
) {}
