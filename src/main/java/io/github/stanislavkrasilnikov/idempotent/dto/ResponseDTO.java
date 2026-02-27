package io.github.stanislavkrasilnikov.idempotent.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ResponseDTO (
        String paymentId,
        String customerId,
        String currency,
        BigDecimal sum,
        Instant createdAt,
        Instant updatedAt
) {}
