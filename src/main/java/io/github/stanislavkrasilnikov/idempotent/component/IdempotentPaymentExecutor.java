package io.github.stanislavkrasilnikov.idempotent.component;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.stanislavkrasilnikov.idempotent.dto.CachedResponse;
import io.github.stanislavkrasilnikov.idempotent.dto.RequestDTO;
import io.github.stanislavkrasilnikov.idempotent.dto.ResponseDTO;
import io.github.stanislavkrasilnikov.idempotent.repository.IdempotencyStore;
import io.github.stanislavkrasilnikov.idempotent.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class IdempotentPaymentExecutor {

    private final PaymentService paymentService;
    private final IdempotencyStore idempotencyStore;
    private final ObjectMapper objectMapper;
    private static final long TTL_HOURS = 24L;

    public IdempotentPaymentExecutor(PaymentService paymentService, IdempotencyStore idempotencyStore, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.idempotencyStore = idempotencyStore;
        this.objectMapper = objectMapper;
    }

    public ResponseEntity<ResponseDTO> execute(String idempotencyKey, RequestDTO requestDTO) {
        String cacheKey = "idempotency:payments:" + idempotencyKey;

        CachedResponse<ResponseDTO> cached = idempotencyStore.get(cacheKey, ResponseDTO.class);
        if(cached != null) {
            if(cached.requestHash() != null && !cached.requestHash().equals(hash(requestDTO))) {
                return ResponseEntity.status(409).build();
            }
            return ResponseEntity.status(cached.statusCode()).body(cached.body());
        }

        ResponseDTO response = paymentService.createPayment(requestDTO);
        idempotencyStore.put(cacheKey, 201, response, requestDTO, TTL_HOURS);
        return ResponseEntity.status(201).body(response);
    }

    private String hash(RequestDTO req) {
        return String.valueOf(objectMapper.valueToTree(req).hashCode());
    }
}
