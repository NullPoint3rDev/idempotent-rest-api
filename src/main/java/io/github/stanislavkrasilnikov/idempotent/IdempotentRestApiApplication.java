package io.github.stanislavkrasilnikov.idempotent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class IdempotentRestApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(IdempotentRestApiApplication.class, args);
    }
}
