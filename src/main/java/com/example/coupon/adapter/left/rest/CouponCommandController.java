package com.example.coupon.adapter.left.rest;

import com.example.coupon.adapter.left.rest.dto.CreateCodesRequest;
import com.example.coupon.adapter.left.rest.dto.CreateCodesResponse;
import com.example.coupon.adapter.left.rest.dto.RedeemCodeRequest;
import com.example.coupon.adapter.left.rest.dto.RedemptionResponse;
import com.example.coupon.core.command.CreateCodesCommand;
import com.example.coupon.core.command.RedeemCodeCommand;
import com.example.coupon.core.model.RedemptionResult;
import com.example.coupon.core.port.left.CreateCodesUseCase;
import com.example.coupon.core.port.left.RedeemCodeUseCase;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/codes")
public class CouponCommandController {
    
    private static final Logger log = LoggerFactory.getLogger(CouponCommandController.class);
    
    private final CreateCodesUseCase createCodesUseCase;
    private final RedeemCodeUseCase redeemCodeUseCase;
    
    public CouponCommandController(CreateCodesUseCase createCodesUseCase, 
                                   RedeemCodeUseCase redeemCodeUseCase) {
        this.createCodesUseCase = createCodesUseCase;
        this.redeemCodeUseCase = redeemCodeUseCase;
    }
    
    @PostMapping
    public ResponseEntity<CreateCodesResponse> createCodes(@Valid @RequestBody CreateCodesRequest request) {
        log.info("Received request to create {} codes for campaign: {}", 
                 request.codes().size(), request.campaign());
        
        CreateCodesCommand command = new CreateCodesCommand(
            request.campaign(),
            request.codes(),
            request.discountPercent(),
            request.expiresAt()
        );
        
        List<String> createdCodes = createCodesUseCase.execute(command);
        
        return ResponseEntity.status(201).body(CreateCodesResponse.from(createdCodes));
    }
    
    @PostMapping("/{code}/redeem")
    public ResponseEntity<RedemptionResponse> redeemCode(
            @PathVariable String code,
            @Valid @RequestBody RedeemCodeRequest request) {
        log.info("Received request to redeem code: {} by user: {}", code, request.userId());
        
        RedeemCodeCommand command = new RedeemCodeCommand(code, request.userId());
        RedemptionResult result = redeemCodeUseCase.execute(command);
        
        RedemptionResponse response = RedemptionResponse.from(result);
        
        return switch (result.status()) {
            case SUCCESS -> ResponseEntity.ok(response);
            case NOT_FOUND -> ResponseEntity.notFound().build();
            case ALREADY_REDEEMED, EXPIRED, FRAUD_DETECTED -> 
                ResponseEntity.status(409).body(response);
            case FRAUD_CHECK_UNAVAILABLE -> 
                ResponseEntity.status(503).body(response);
        };
    }
}
