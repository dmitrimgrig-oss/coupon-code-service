package com.example.coupon.adapter.right.kafka;

import com.example.coupon.core.event.CodeCreatedEvent;
import com.example.coupon.core.event.CodeRedeemedEvent;
import com.example.coupon.core.port.right.EventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaEventPublisher implements EventPublisher {
    
    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);
    
    private static final String COUPON_EVENTS_TOPIC = "coupon.events";
    
    private final KafkaTemplate<String, Object> kafkaTemplate;
    
    public KafkaEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }
    
    @Override
    public void publish(CodeCreatedEvent event) {
        log.info("Publishing CodeCreatedEvent for code: {}", event.code());
        kafkaTemplate.send(COUPON_EVENTS_TOPIC, event.code(), event);
    }
    
    @Override
    public void publish(CodeRedeemedEvent event) {
        log.info("Publishing CodeRedeemedEvent for code: {}", event.code());
        kafkaTemplate.send(COUPON_EVENTS_TOPIC, event.eventId().toString(), event);
    }
}
