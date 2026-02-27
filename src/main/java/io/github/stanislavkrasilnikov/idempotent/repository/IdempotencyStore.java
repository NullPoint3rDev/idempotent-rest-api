package io.github.stanislavkrasilnikov.idempotent.repository;

import io.github.stanislavkrasilnikov.idempotent.dto.CachedResponse;

public interface IdempotencyStore {
    <T> CachedResponse<T> get(String key, Class<T> responseType);
    void put(String key, int statusCode, Object responseBody, Object requestBody, long ttlHours);
}
