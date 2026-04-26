package com.example.minimq.controller;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final RedisTemplate<String, String> redisTemplate;

    public HealthController(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @GetMapping
    public Map<String, Object> health() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "UP");
        response.put("service", "mini-mq");
        response.put("timestamp", Instant.now().toString());
        return response;
    }

    @GetMapping("/redis")
    public Map<String, Object> redisHealth() {
        String key = "mini-mq:health:check:" + UUID.randomUUID();
        String value = Instant.now().toString();

        redisTemplate.opsForValue().set(key, value);
        String storedValue = redisTemplate.opsForValue().get(key);
        Long expireSeconds = redisTemplate.getExpire(key);
        redisTemplate.delete(key);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "UP");
        response.put("redisWriteRead", value.equals(storedValue));
        response.put("key", key);
        response.put("value", storedValue);
        response.put("ttlSeconds", expireSeconds);
        return response;
    }
}
