package io.github.stanislavkrasilnikov.idempotent.model;

import java.math.BigDecimal;
import java.time.Instant;

public record Payment(
        String paymentId,
        String customerId,
        String currency,
        BigDecimal sum,
        Instant createdAt,
        Instant updatedAt
) {}
