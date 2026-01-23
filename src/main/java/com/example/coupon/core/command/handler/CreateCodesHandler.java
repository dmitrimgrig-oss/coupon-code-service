package com.example.coupon.core.command.handler;

import com.example.coupon.core.command.CreateCodesCommand;
import com.example.coupon.core.event.CodeCreatedEvent;
import com.example.coupon.core.model.Coupon;
import com.example.coupon.core.model.CouponCode;
import com.example.coupon.core.port.left.CreateCodesUseCase;
import com.example.coupon.core.port.right.CouponStateStore;
import com.example.coupon.core.port.right.EventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CreateCodesHandler implements CreateCodesUseCase {
    
    private static final Logger log = LoggerFactory.getLogger(CreateCodesHandler.class);
    
    private final CouponStateStore stateStore;
    private final EventPublisher eventPublisher;
    
    public CreateCodesHandler(CouponStateStore stateStore, EventPublisher eventPublisher) {
        this.stateStore = stateStore;
        this.eventPublisher = eventPublisher;
    }
    
    @Override
    public List<String> execute(CreateCodesCommand command) {
        log.info("Creating {} codes for campaign: {}", command.codes().size(), command.campaign());
        
        List<Coupon> coupons = new ArrayList<>();
        List<String> createdCodes = new ArrayList<>();
        
        for (String codeStr : command.codes()) {
            CouponCode code = CouponCode.of(codeStr);
            
            if (stateStore.exists(code)) {
                log.warn("Code {} already exists, skipping", code);
                continue;
            }
            
            Coupon coupon = Coupon.create(
                code,
                command.campaign(),
                command.discountPercent(),
                command.expiresAt()
            );
            
            coupons.add(coupon);
            createdCodes.add(code.value());
        }
        
        stateStore.saveAll(coupons);
        
        for (Coupon coupon : coupons) {
            CodeCreatedEvent event = CodeCreatedEvent.from(
                coupon.getId(),
                coupon.getCode().value(),
                coupon.getCampaign(),
                coupon.getDiscountPercent(),
                coupon.getExpiresAt(),
                coupon.getCreatedAt()
            );
            eventPublisher.publish(event);
        }
        
        log.info("Successfully created {} codes", createdCodes.size());
        return createdCodes;
    }
}
