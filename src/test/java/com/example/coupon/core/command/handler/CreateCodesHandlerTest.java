package com.example.coupon.core.command.handler;

import com.example.coupon.core.command.CreateCodesCommand;
import com.example.coupon.core.model.CouponCode;
import com.example.coupon.core.port.right.CouponStateStore;
import com.example.coupon.core.port.right.EventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import com.example.coupon.core.event.CodeCreatedEvent;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateCodesHandlerTest {
    
    @Mock
    private CouponStateStore stateStore;
    
    @Mock
    private EventPublisher eventPublisher;
    
    private CreateCodesHandler handler;
    
    @BeforeEach
    void setUp() {
        handler = new CreateCodesHandler(stateStore, eventPublisher);
    }
    
    @Test
    void shouldCreateMultipleCodes() {
        // Given
        List<String> codes = List.of("CODE-001", "CODE-002", "CODE-003");
        CreateCodesCommand command = new CreateCodesCommand(
            "Winter Sale",
            codes,
            25,
            Instant.now().plus(90, ChronoUnit.DAYS)
        );
        
        when(stateStore.exists(any(CouponCode.class))).thenReturn(false);
        
        // When
        List<String> result = handler.execute(command);
        
        // Then
        assertThat(result).hasSize(3);
        assertThat(result).containsExactlyInAnyOrder("CODE-001", "CODE-002", "CODE-003");
        verify(stateStore).saveAll(any());
        verify(eventPublisher, times(3)).publish(any(CodeCreatedEvent.class));
    }
    
    @Test
    void shouldSkipExistingCodes() {
        // Given
        List<String> codes = List.of("NEW-CODE", "EXISTING");
        CreateCodesCommand command = new CreateCodesCommand(
            "Test Campaign",
            codes,
            10,
            null
        );
        
        when(stateStore.exists(CouponCode.of("NEW-CODE"))).thenReturn(false);
        when(stateStore.exists(CouponCode.of("EXISTING"))).thenReturn(true);
        
        // When
        List<String> result = handler.execute(command);
        
        // Then
        assertThat(result.size()).isEqualTo(1);
    }
    
    @Test
    void shouldPublishEventsForEachCreatedCode() {
        // Given
        CreateCodesCommand command = new CreateCodesCommand(
            "Flash Sale",
            List.of("FLASH-1", "FLASH-2"),
            50,
            Instant.now().plus(1, ChronoUnit.HOURS)
        );
        
        when(stateStore.exists(any(CouponCode.class))).thenReturn(false);
        
        // When
        handler.execute(command);
        
        // Then
        verify(eventPublisher, times(2)).publish(any(CodeCreatedEvent.class));
    }
    
    @Test
    void shouldNotPublishEventsWhenAllCodesExist() {
        // Given
        CreateCodesCommand command = new CreateCodesCommand(
            "Retry Campaign",
            List.of("EXISTS-1", "EXISTS-2"),
            15,
            null
        );
        
        when(stateStore.exists(any(CouponCode.class))).thenReturn(true);
        
        // When
        List<String> result = handler.execute(command);
        
        // Then
        assertThat(result).isEmpty();
        verify(eventPublisher, never()).publish(any(CodeCreatedEvent.class));
    }
}
