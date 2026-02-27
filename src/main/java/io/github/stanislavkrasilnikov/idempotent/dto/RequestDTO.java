package io.github.stanislavkrasilnikov.idempotent.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record RequestDTO (
        String customerId,
        String currency,
        BigDecimal sum
) {}
