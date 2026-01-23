package com.example.coupon.adapter.left.rest.dto;

import java.util.List;

public record CreateCodesResponse(
    List<String> createdCodes,
    int count
) {
    public static CreateCodesResponse from(List<String> codes) {
        return new CreateCodesResponse(codes, codes.size());
    }
}
