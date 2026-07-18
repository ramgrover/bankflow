package com.bankflow.notification.messaging;

import com.bankflow.notification.service.NotificationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;

/**
 * Consumes transfer events from the Redis channel and fans them out into a
 * "sent" notification for the sender and a "received" one for the recipient.
 */
@Component
public class TransferEventListener implements MessageListener {

    private static final Logger log = LoggerFactory.getLogger(TransferEventListener.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public TransferEventListener(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String payload = new String(message.getBody(), StandardCharsets.UTF_8);
        try {
            JsonNode event = objectMapper.readTree(payload);
            String reference = event.path("reference").asText();
            BigDecimal amount = new BigDecimal(event.path("amount").asText("0"))
                    .setScale(2, RoundingMode.HALF_UP);
            long senderUserId = event.path("senderUserId").asLong();
            long recipientUserId = event.path("recipientUserId").asLong();

            notificationService.createTransferSent(
                    senderUserId, reference, amount,
                    event.path("toAccount").asText(),
                    event.path("recipientName").asText("the recipient"));

            if (recipientUserId != senderUserId) {
                notificationService.createTransferReceived(
                        recipientUserId, reference, amount,
                        event.path("fromAccount").asText(),
                        event.path("senderName").asText("a BankFlow customer"));
            }
            log.info("Processed transfer event {}", reference);
        } catch (Exception e) {
            log.error("Could not process transfer event payload: {}", payload, e);
        }
    }
}
