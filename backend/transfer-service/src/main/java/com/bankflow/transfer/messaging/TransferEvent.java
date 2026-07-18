package com.bankflow.transfer.messaging;

import java.math.BigDecimal;

/** Event published to Redis after a transfer completes. */
public record TransferEvent(
        String reference,
        String fromAccount,
        String toAccount,
        BigDecimal amount,
        Long senderUserId,
        Long recipientUserId,
        String senderName,
        String recipientName,
        String description,
        String occurredAt) {

    public static final String CHANNEL = "bankflow.transfer-events";
}
