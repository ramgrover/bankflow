package com.bankflow.transfer.dto;

import com.bankflow.transfer.entity.Transfer;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class TransferDtos {

    private TransferDtos() {
    }

    public record TransferRequest(
            @NotBlank String fromAccount,
            @NotBlank String toAccount,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
            @Size(max = 200) String description) {
    }

    public record TransferResponse(
            String reference,
            String fromAccount,
            String toAccount,
            BigDecimal amount,
            String status,
            String description,
            String recipientName,
            String failureReason,
            Instant createdAt) {

        public static TransferResponse from(Transfer transfer) {
            return new TransferResponse(
                    transfer.getReference(),
                    transfer.getFromAccount(),
                    transfer.getToAccount(),
                    transfer.getAmount(),
                    transfer.getStatus().name(),
                    transfer.getDescription(),
                    transfer.getRecipientName(),
                    transfer.getFailureReason(),
                    transfer.getCreatedAt());
        }
    }
}
