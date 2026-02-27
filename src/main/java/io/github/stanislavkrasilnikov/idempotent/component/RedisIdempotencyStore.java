package io.github.stanislavkrasilnikov.idempotent.component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.stanislavkrasilnikov.idempotent.dto.CachedResponse;
import io.github.stanislavkrasilnikov.idempotent.repository.IdempotencyStore;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RedisIdempotencyStore implements IdempotencyStore {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisIdempotencyStore(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    private static record StoredEntry(int statusCode, String bodyJson, String requestHash) {}

    @Override
    public <T> CachedResponse<T> get(String key, Class<T> responseType) {
        String json = redisTemplate.opsForValue().get(key);
        if(json == null || json.isBlank()) return null;
        try {
            StoredEntry entry = objectMapper.readValue(json, StoredEntry.class);
            T body = objectMapper.readValue(entry.bodyJson(), responseType);
            return new CachedResponse<>(entry.statusCode(), body, entry.requestHash());
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void put(String key, int statusCode, Object responseBody, Object requestBody, long ttlHours) {
        String requestHash = requestBody == null ? null : hashRequest(requestBody);
        try {
            String bodyJson = objectMapper.writeValueAsString(responseBody);
            StoredEntry entry = new StoredEntry(statusCode, bodyJson, requestHash);
            String json = objectMapper.writeValueAsString(entry);
            redisTemplate.opsForValue().set(key, json, Duration.ofHours(ttlHours));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

    }

    private String hashRequest(Object requestBody) {
        return String.valueOf(objectMapper.valueToTree(requestBody).hashCode());
    }
}
