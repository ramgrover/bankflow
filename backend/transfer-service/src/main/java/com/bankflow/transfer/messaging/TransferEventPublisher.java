package com.bankflow.transfer.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes transfer events to a Redis channel. Publishing is best-effort by
 * design: a notification outage must never fail a money movement that has
 * already committed.
 */
@Component
public class TransferEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(TransferEventPublisher.class);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public TransferEventPublisher(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public void publish(TransferEvent event) {
        try {
            redisTemplate.convertAndSend(TransferEvent.CHANNEL, objectMapper.writeValueAsString(event));
            log.info("Published transfer event {} to {}", event.reference(), TransferEvent.CHANNEL);
        } catch (Exception e) {
            log.warn("Could not publish transfer event {} — continuing without notification: {}",
                    event.reference(), e.getMessage());
        }
    }
}
