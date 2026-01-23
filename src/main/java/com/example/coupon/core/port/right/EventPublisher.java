package com.example.coupon.core.port.right;

import com.example.coupon.core.event.CodeCreatedEvent;
import com.example.coupon.core.event.CodeRedeemedEvent;

/**
 * Driven port for publishing domain events to the message bus (Kafka).
 */
public interface EventPublisher {
    
    /**
     * Publishes a code created event.
     */
    void publish(CodeCreatedEvent event);
    
    /**
     * Publishes a code redeemed event.
     */
    void publish(CodeRedeemedEvent event);
}
