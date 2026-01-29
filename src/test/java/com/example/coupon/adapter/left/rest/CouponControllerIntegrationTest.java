package com.example.coupon.adapter.left.rest;

import com.example.coupon.adapter.left.rest.dto.CreateCodesRequest;
import com.example.coupon.adapter.left.rest.dto.RedeemCodeRequest;
import com.example.coupon.core.event.CodeCreatedEvent;
import com.example.coupon.core.model.FraudCheckResult;
import com.example.coupon.core.port.right.CouponStateStore;
import com.example.coupon.core.port.right.EventPublisher;
import com.example.coupon.core.port.right.FraudDetectionPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for the Coupon API.
 * <p>
 * Note: These tests require Redis and Kafka to be running.
 * Use docker-compose up -d before running.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CouponControllerIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @SpyBean
    private CouponStateStore stateStore;
    
    @SpyBean
    private EventPublisher eventPublisher;
    
    @MockBean
    private FraudDetectionPort fraudDetection;
    
    @BeforeEach
    void setUp() {
        when(fraudDetection.check(anyString(), anyString()))
            .thenReturn(FraudCheckResult.approve());
    }
    
    @Test
    void shouldCreateCodes() throws Exception {
        String uniqueId = UUID.randomUUID().toString().substring(0, 8);
        CreateCodesRequest request = new CreateCodesRequest(
            "Test Campaign",
            List.of("TEST-" + uniqueId + "-001", "TEST-" + uniqueId + "-002"),
            20,
            Instant.now().plus(30, ChronoUnit.DAYS)
        );
        
        mockMvc.perform(post("/api/codes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.count").value(2))
            .andExpect(jsonPath("$.createdCodes").isArray());
        
        // Verify events were published for each code
        ArgumentCaptor<CodeCreatedEvent> captor = ArgumentCaptor.forClass(CodeCreatedEvent.class);
        verify(eventPublisher, times(2)).publish(captor.capture());
    }
    
    @Test
    void shouldRedeemCode() throws Exception {
        // First create the code
        String uniqueId = UUID.randomUUID().toString().substring(0, 8);
        String code = "REDEEM-" + uniqueId;
        
        CreateCodesRequest createRequest = new CreateCodesRequest(
            "Test Campaign",
            List.of(code),
            20,
            Instant.now().plus(30, ChronoUnit.DAYS)
        );
        
        mockMvc.perform(post("/api/codes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
            .andExpect(status().isCreated());
        
        // Then redeem it
        RedeemCodeRequest request = new RedeemCodeRequest("user-123");
        
        mockMvc.perform(post("/api/codes/{code}/redeem", code)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SUCCESS"));
    }
    
    @Test
    void concurrentRedemptionsShouldNotBothSucceed() throws Exception {
        // First create the code
        String uniqueId = UUID.randomUUID().toString().substring(0, 8);
        String code = "CONCURRENT-" + uniqueId;
        
        CreateCodesRequest createRequest = new CreateCodesRequest(
            "Test Campaign",
            List.of(code),
            20,
            Instant.now().plus(30, ChronoUnit.DAYS)
        );
        
        mockMvc.perform(post("/api/codes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
            .andExpect(status().isCreated());
        
        // Try to redeem twice
        RedeemCodeRequest request = new RedeemCodeRequest("user-789");
        String requestBody = objectMapper.writeValueAsString(request);

        // Two threads, both waiting for the latch
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);

        Callable<Integer> task = () -> {
            latch.await(); // both threads start at the same time
            return mockMvc.perform(post("/api/codes/{code}/redeem", code)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        };

        Future<Integer> first = executor.submit(task);
        Future<Integer> second = executor.submit(task);

        latch.countDown(); // release both threads simultaneously

        int status1 = first.get();
        int status2 = second.get();

        executor.shutdown();

        // One must succeed (200), one must fail (409)
        List<Integer> statuses = List.of(status1, status2);

        // Assert one success and one failure
        assertTrue(statuses.contains(200), "One request should succeed");
        assertTrue(statuses.stream().anyMatch(s -> s == 409), "One request should fail");
    }
}
