package com.example.coupon.integration;

import com.example.coupon.adapter.left.rest.dto.CreateCodesRequest;
import com.example.coupon.adapter.left.rest.dto.RedeemCodeRequest;
import com.example.coupon.core.model.FraudCheckResult;
import com.example.coupon.core.port.right.FraudDetectionPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for the create and redeem flow.
 * 
 * Note: These tests require Redis and Kafka to be running.
 * Use docker-compose up -d before running.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CreateAndRedeemIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @MockBean
    private FraudDetectionPort fraudDetection;
    
    @BeforeEach
    void setUp() {
        when(fraudDetection.check(anyString(), anyString()))
            .thenReturn(FraudCheckResult.approve());
    }
    
    /**
     * Tests the full create → redeem flow.
     */
    @Test
    void shouldCreateAndRedeemCode() throws Exception {
        String code = "TEST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        
        // Create
        CreateCodesRequest createRequest = new CreateCodesRequest(
            "Integration Test",
            List.of(code),
            25,
            Instant.now().plus(1, ChronoUnit.DAYS)
        );
        
        mockMvc.perform(post("/api/codes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
            .andExpect(status().isCreated());
        
        RedeemCodeRequest redeemRequest = new RedeemCodeRequest("user-123");
        
        mockMvc.perform(post("/api/codes/{code}/redeem", code)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(redeemRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SUCCESS"))
            .andExpect(jsonPath("$.discountPercent").value(25));
    }
    
    /**
     * Tests that a redeemed code cannot be redeemed again.
     */
    @Test
    void shouldRejectSecondRedemption() throws Exception {
        String code = "ONCE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        
        // Create
        CreateCodesRequest createRequest = new CreateCodesRequest(
            "Single Use Test",
            List.of(code),
            10,
            Instant.now().plus(1, ChronoUnit.DAYS)
        );
        
        mockMvc.perform(post("/api/codes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
            .andExpect(status().isCreated());
        
        RedeemCodeRequest redeemRequest = new RedeemCodeRequest("user-first");
        
        mockMvc.perform(post("/api/codes/{code}/redeem", code)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(redeemRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SUCCESS"));
        
        RedeemCodeRequest secondRequest = new RedeemCodeRequest("user-second");
        
        mockMvc.perform(post("/api/codes/{code}/redeem", code)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(secondRequest)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value("ALREADY_REDEEMED"));
    }
    
    /**
     * Multiple users try to redeem the same code at the same time.
     * Only ONE should succeed.
     */
    @Test
    void shouldOnlyAllowOneRedemptionUnderConcurrentLoad() throws Exception {
        String code = "RACE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        
        // Create the code
        CreateCodesRequest createRequest = new CreateCodesRequest(
            "Race Condition Test",
            List.of(code),
            50,
            Instant.now().plus(1, ChronoUnit.DAYS)
        );
        
        mockMvc.perform(post("/api/codes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
            .andExpect(status().isCreated());
        
        // Concurrent redemption attempts
        int numThreads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(numThreads);
        
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger alreadyRedeemedCount = new AtomicInteger(0);
        
        for (int i = 0; i < numThreads; i++) {
            final String userId = "user-" + i;
            executor.submit(() -> {
                try {
                    startLatch.await(); // Wait for all threads to be ready
                    
                    RedeemCodeRequest request = new RedeemCodeRequest(userId);
                    
                    var result = mockMvc.perform(post("/api/codes/{code}/redeem", code)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                        .andReturn();
                    
                    int status = result.getResponse().getStatus();
                    if (status == 200) {
                        successCount.incrementAndGet();
                    } else if (status == 409) {
                        alreadyRedeemedCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    doneLatch.countDown();
                }
            });
        }
        
        startLatch.countDown();
        
        doneLatch.await();
        executor.shutdown();
        
        assertThat(successCount.get())
            .as("Exactly one redemption should succeed")
            .isEqualTo(1);
        
        assertThat(alreadyRedeemedCount.get())
            .as("All others should get ALREADY_REDEEMED")
            .isEqualTo(numThreads - 1);
    }
}
