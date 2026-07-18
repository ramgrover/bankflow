package com.bankflow.account.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Contracts for the internal balance-mutation endpoints used by the
 * transfer service.
 */
public final class BalanceChangeDtos {

    private BalanceChangeDtos() {
    }

    public record BalanceChangeRequest(
            @NotBlank String accountNumber,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
            @NotBlank String reference) {
    }

    public record BalanceChangeResponse(
            String accountNumber,
            BigDecimal newBalance,
            Long ownerUserId,
            String ownerName) {
    }
}
