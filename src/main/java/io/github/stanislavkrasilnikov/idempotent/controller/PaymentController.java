package io.github.stanislavkrasilnikov.idempotent.controller;

import io.github.stanislavkrasilnikov.idempotent.component.IdempotentPaymentExecutor;
import io.github.stanislavkrasilnikov.idempotent.dto.RequestDTO;
import io.github.stanislavkrasilnikov.idempotent.dto.ResponseDTO;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;


@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final IdempotentPaymentExecutor paymentExecutor;

    public PaymentController(IdempotentPaymentExecutor paymentExecutor) {
        this.paymentExecutor = paymentExecutor;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResponseDTO> createPayment(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody @Valid RequestDTO requestDTO
    ) {
        if(idempotencyKey == null || idempotencyKey.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return paymentExecutor.execute(idempotencyKey, requestDTO);
    }
}
