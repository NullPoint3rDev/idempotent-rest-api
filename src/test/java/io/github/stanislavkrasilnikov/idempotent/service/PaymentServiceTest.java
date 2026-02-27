package io.github.stanislavkrasilnikov.idempotent.service;

import io.github.stanislavkrasilnikov.idempotent.dto.RequestDTO;
import io.github.stanislavkrasilnikov.idempotent.dto.ResponseDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentServiceTest {

    private final PaymentService paymentService = new PaymentService();

    @Test
    void createPayment_returnsResponseWithGeneratedIdAndTimestamps() {
        RequestDTO request = new RequestDTO("customer-1", "USD", new BigDecimal("99.99"));

        ResponseDTO response = paymentService.createPayment(request);

        assertThat(response).isNotNull();
        assertThat(response.paymentId()).isNotBlank();
        assertThat(response.customerId()).isEqualTo("customer-1");
        assertThat(response.currency()).isEqualTo("USD");
        assertThat(response.sum()).isEqualByComparingTo(new BigDecimal("99.99"));
        assertThat(response.createdAt()).isNotNull();
        assertThat(response.updatedAt()).isNotNull();
        assertThat(response.createdAt()).isEqualTo(response.updatedAt());
    }

    @Test
    void createPayment_eachCallGeneratesDifferentPaymentId() {
        RequestDTO request = new RequestDTO("c", "EUR", BigDecimal.ONE);

        ResponseDTO first = paymentService.createPayment(request);
        ResponseDTO second = paymentService.createPayment(request);

        assertThat(first.paymentId()).isNotEqualTo(second.paymentId());
    }
}
