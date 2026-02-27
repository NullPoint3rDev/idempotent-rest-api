package io.github.stanislavkrasilnikov.idempotent.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests with Redis via Testcontainers. Require Docker.
 * Run with: RUN_REDIS_IT=true ./gradlew test
 */
@EnabledIfEnvironmentVariable(named = "RUN_REDIS_IT", matches = "true")
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class PaymentControllerIntegrationTest {

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379).toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createPayment_withoutIdempotencyKey_returns400() throws Exception {
        String body = """
                {"customerId":"c1","currency":"USD","sum":100}
                """;
        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createPayment_withIdempotencyKey_returns201AndSameResponseOnRepeat() throws Exception {
        String key = "idem-key-1";
        String body = """
                {"customerId":"alice","currency":"EUR","sum":50.00}
                """;

        String first = mockMvc.perform(post("/api/payments")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentId", notNullValue()))
                .andExpect(jsonPath("$.customerId").value("alice"))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.sum").value(50.00))
                .andReturn().getResponse().getContentAsString();

        String second = mockMvc.perform(post("/api/payments")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        // Same idempotency key + same body -> same response (including paymentId)
        assertThat(second).isEqualTo(first);
    }

    @Test
    void createPayment_sameKeyDifferentBody_returns409() throws Exception {
        String key = "idem-key-conflict";
        String body1 = """
                {"customerId":"bob","currency":"USD","sum":10}
                """;
        String body2 = """
                {"customerId":"bob","currency":"USD","sum":20}
                """;

        mockMvc.perform(post("/api/payments")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body1))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/payments")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body2))
                .andExpect(status().isConflict());
    }
}
