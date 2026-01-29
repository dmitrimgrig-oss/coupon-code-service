package com.example.coupon.adapter.right.redis;

import com.example.coupon.core.model.Coupon;
import com.example.coupon.core.model.CouponCode;
import com.example.coupon.core.port.right.CouponStateStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Component
public class RedisCouponStateStore implements CouponStateStore {
    
    private static final Logger log = LoggerFactory.getLogger(RedisCouponStateStore.class);
    private static final String COUPON_KEY_PREFIX = "coupon:";
    private static final String USED_CODES_SET = "coupon:used";
    
    private final RedisTemplate<String, Object> redisTemplate;
    
    public RedisCouponStateStore(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }
    
    @Override
    public void save(Coupon coupon) {
        String key = COUPON_KEY_PREFIX + coupon.getCode().value();
        Map<String, Object> hash = couponToHash(coupon);
        redisTemplate.opsForHash().putAll(key, hash);
        
        // Set expiry if the coupon has an expiration date (with some buffer)
        if (coupon.getExpiresAt() != null) {
            long ttlSeconds = coupon.getExpiresAt().getEpochSecond() - Instant.now().getEpochSecond() + 86400;
            if (ttlSeconds > 0) {
                redisTemplate.expire(key, ttlSeconds, TimeUnit.SECONDS);
            }
        }
        
        // If redeemed, add to used set
        if (coupon.isRedeemed()) {
            redisTemplate.opsForSet().add(USED_CODES_SET, coupon.getCode().value());
        }
        
        log.debug("Saved coupon to Redis: {}", coupon.getCode());
    }
    
    @Override
    public void saveAll(List<Coupon> coupons) {
        for (Coupon coupon : coupons) {
            save(coupon);
        }
    }
    
    @Override
    public Optional<Coupon> findByCode(CouponCode code) {
        String key = COUPON_KEY_PREFIX + code.value();
        Map<Object, Object> hash = redisTemplate.opsForHash().entries(key);
        
        if (hash.isEmpty()) {
            return Optional.empty();
        }
        
        return Optional.of(hashToCoupon(hash, code));
    }
    
    @Override
    public boolean markAsRedeemed(CouponCode code, String userId) {
        String key = COUPON_KEY_PREFIX + code.value();

        String script =
                "local redeemed = redis.call('HGET', KEYS[1], 'redeemed') " +
        "if redeemed == false or redeemed == 'false' then " +
        "  redis.call('HSET', KEYS[1], 'redeemed', 'true') " +
        "  redis.call('HSET', KEYS[1], 'redeemedAt', ARGV[1]) " +
        "  redis.call('HSET', KEYS[1], 'redeemedBy', ARGV[2]) " +
        "  redis.call('SADD', KEYS[2], KEYS[1]) " +
        "  return 1 " +
        "else " +
        "  return 0 " +
        "end";

        Long result = redisTemplate.execute(
                (RedisCallback<Long>) connection ->
                        connection.scriptingCommands().eval(
                                script.getBytes(),
                                ReturnType.INTEGER,
                                2,
                                key.getBytes(),
                                USED_CODES_SET.getBytes(),
                                Instant.now().toString().getBytes(),
                                userId.getBytes()
                        )
        );

        return result != null && result == 1;
    }
    
    @Override
    public boolean exists(CouponCode code) {
        String key = COUPON_KEY_PREFIX + code.value();
        return redisTemplate.hasKey(key);
    }
    
    private Map<String, Object> couponToHash(Coupon coupon) {
        Map<String, Object> hash = new HashMap<>();
        hash.put("id", coupon.getId().toString());
        hash.put("code", coupon.getCode().value());
        hash.put("campaign", coupon.getCampaign());
        hash.put("discountPercent", coupon.getDiscountPercent().toString());
        hash.put("createdAt", coupon.getCreatedAt().toString());
        hash.put("redeemed", String.valueOf(coupon.isRedeemed()));
        
        if (coupon.getExpiresAt() != null) {
            hash.put("expiresAt", coupon.getExpiresAt().toString());
        }
        if (coupon.getRedeemedAt() != null) {
            hash.put("redeemedAt", coupon.getRedeemedAt().toString());
        }
        if (coupon.getRedeemedBy() != null) {
            hash.put("redeemedBy", coupon.getRedeemedBy());
        }
        
        return hash;
    }
    
    private Coupon hashToCoupon(Map<Object, Object> hash, CouponCode code) {
        return new Coupon(
            UUID.fromString((String) hash.get("id")),
            code,
            (String) hash.get("campaign"),
            Integer.parseInt((String) hash.get("discountPercent")),
            hash.get("expiresAt") != null ? Instant.parse((String) hash.get("expiresAt")) : null,
            Instant.parse((String) hash.get("createdAt")),
            Boolean.parseBoolean((String) hash.get("redeemed")),
            hash.get("redeemedAt") != null ? Instant.parse((String) hash.get("redeemedAt")) : null,
            (String) hash.get("redeemedBy")
        );
    }
}
