package io.github.stanislavkrasilnikov.idempotent.component;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.stanislavkrasilnikov.idempotent.dto.CachedResponse;
import io.github.stanislavkrasilnikov.idempotent.dto.RequestDTO;
import io.github.stanislavkrasilnikov.idempotent.dto.ResponseDTO;
import io.github.stanislavkrasilnikov.idempotent.repository.IdempotencyStore;
import io.github.stanislavkrasilnikov.idempotent.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdempotentPaymentExecutorTest {

    @Mock
    private PaymentService paymentService;
    @Mock
    private IdempotencyStore idempotencyStore;

    private IdempotentPaymentExecutor executor;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        executor = new IdempotentPaymentExecutor(paymentService, idempotencyStore, objectMapper);
    }

    @Test
    void execute_whenCacheEmpty_callsServiceAndPutsResult() {
        String key = "my-key";
        RequestDTO request = new RequestDTO("c1", "USD", new BigDecimal("10"));
        ResponseDTO response = new ResponseDTO(
                "pay-1", "c1", "USD", new BigDecimal("10"), Instant.now(), Instant.now()
        );
        when(idempotencyStore.get("idempotency:payments:" + key, ResponseDTO.class)).thenReturn(null);
        when(paymentService.createPayment(request)).thenReturn(response);

        ResponseEntity<ResponseDTO> result = executor.execute(key, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isEqualTo(response);
        verify(paymentService).createPayment(request);
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Integer> statusCaptor = ArgumentCaptor.forClass(Integer.class);
        ArgumentCaptor<ResponseDTO> bodyCaptor = ArgumentCaptor.forClass(ResponseDTO.class);
        ArgumentCaptor<Long> ttlCaptor = ArgumentCaptor.forClass(Long.class);
        verify(idempotencyStore).put(keyCaptor.capture(), statusCaptor.capture(), bodyCaptor.capture(), eq(request), ttlCaptor.capture());
        assertThat(keyCaptor.getValue()).isEqualTo("idempotency:payments:" + key);
        assertThat(statusCaptor.getValue()).isEqualTo(201);
        assertThat(bodyCaptor.getValue()).isEqualTo(response);
        assertThat(ttlCaptor.getValue()).isEqualTo(24L);
    }

    @Test
    void execute_whenCacheHitWithSameRequest_returnsCachedResponseWithoutCallingService() {
        String key = "same-key";
        RequestDTO request = new RequestDTO("c1", "EUR", new BigDecimal("50"));
        ResponseDTO cachedBody = new ResponseDTO(
                "pay-99", "c1", "EUR", new BigDecimal("50"), Instant.now(), Instant.now()
        );
        String requestHash = String.valueOf(objectMapper.valueToTree(request).hashCode());
        CachedResponse<ResponseDTO> cached = new CachedResponse<>(201, cachedBody, requestHash);
        when(idempotencyStore.get("idempotency:payments:" + key, ResponseDTO.class)).thenReturn(cached);

        ResponseEntity<ResponseDTO> result = executor.execute(key, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isEqualTo(cachedBody);
        verify(paymentService, never()).createPayment(any());
        verify(idempotencyStore, never()).put(any(), anyInt(), any(), any(), anyLong());
    }

    @Test
    void execute_whenCacheHitWithDifferentRequest_returns409() {
        String key = "same-key";
        RequestDTO request = new RequestDTO("c1", "EUR", new BigDecimal("50"));
        ResponseDTO cachedBody = new ResponseDTO(
                "pay-99", "c1", "EUR", new BigDecimal("50"), Instant.now(), Instant.now()
        );
        CachedResponse<ResponseDTO> cached = new CachedResponse<>(201, cachedBody, "other-hash");
        when(idempotencyStore.get("idempotency:payments:" + key, ResponseDTO.class)).thenReturn(cached);

        ResponseEntity<ResponseDTO> result = executor.execute(key, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(result.getBody()).isNull();
        verify(paymentService, never()).createPayment(any());
        verify(idempotencyStore, never()).put(any(), anyInt(), any(), any(), anyLong());
    }

    @Test
    void execute_whenCacheHitWithNullRequestHash_returnsCachedResponse() {
        String key = "key-null-hash";
        RequestDTO request = new RequestDTO("c1", "USD", BigDecimal.ONE);
        ResponseDTO cachedBody = new ResponseDTO(
                "pay-1", "c1", "USD", BigDecimal.ONE, Instant.now(), Instant.now()
        );
        CachedResponse<ResponseDTO> cached = new CachedResponse<>(201, cachedBody, null);
        when(idempotencyStore.get("idempotency:payments:" + key, ResponseDTO.class)).thenReturn(cached);

        ResponseEntity<ResponseDTO> result = executor.execute(key, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isEqualTo(cachedBody);
        verify(paymentService, never()).createPayment(any());
    }
}
