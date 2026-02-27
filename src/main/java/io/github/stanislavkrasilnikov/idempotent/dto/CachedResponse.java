package io.github.stanislavkrasilnikov.idempotent.dto;

public record CachedResponse<T>(
        int statusCode,
        T body,
        String requestHash
) {}
