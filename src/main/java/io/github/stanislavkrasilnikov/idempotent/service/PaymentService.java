package io.github.stanislavkrasilnikov.idempotent.service;

import io.github.stanislavkrasilnikov.idempotent.dto.RequestDTO;
import io.github.stanislavkrasilnikov.idempotent.dto.ResponseDTO;
import io.github.stanislavkrasilnikov.idempotent.model.Payment;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentService {

    public ResponseDTO createPayment(RequestDTO requestDTO) {
        Instant now = Instant.now();
        String paymentId = UUID.randomUUID().toString();

        Payment payment = new Payment(
                paymentId,
                requestDTO.customerId(),
                requestDTO.currency(),
                requestDTO.sum(),
                now,
                now
        );

        return new ResponseDTO(
                payment.paymentId(),
                payment.customerId(),
                payment.currency(),
                payment.sum(),
                payment.createdAt(),
                payment.updatedAt()
        );
    }
}
