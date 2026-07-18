package com.bankflow.transfer.client;

import com.bankflow.transfer.exception.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;

import java.io.InputStream;

/**
 * Translates 4xx replies from the account service into BusinessExceptions so
 * they surface as clean API errors and are ignored by the circuit breaker.
 * 5xx and transport failures keep Feign's default (retryable) semantics.
 */
public class FeignErrorDecoderConfig {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Bean
    public ErrorDecoder errorDecoder() {
        ErrorDecoder fallback = new ErrorDecoder.Default();
        return (methodKey, response) -> {
            if (response.status() >= 400 && response.status() < 500) {
                HttpStatus status = HttpStatus.resolve(response.status());
                return new BusinessException(
                        status != null ? status : HttpStatus.BAD_REQUEST,
                        extractMessage(response));
            }
            return fallback.decode(methodKey, response);
        };
    }

    private String extractMessage(Response response) {
        try (InputStream bodyStream = response.body().asInputStream()) {
            JsonNode body = objectMapper.readTree(bodyStream);
            if (body.hasNonNull("message")) {
                return body.get("message").asText();
            }
        } catch (Exception ignored) {
            // fall through to the generic message
        }
        return "Transfer rejected by account service";
    }
}
