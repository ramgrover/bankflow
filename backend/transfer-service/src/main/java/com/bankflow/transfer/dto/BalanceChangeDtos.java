package com.bankflow.transfer.dto;

import java.math.BigDecimal;

/** Mirror of the account service's internal balance-change contract. */
public final class BalanceChangeDtos {

    private BalanceChangeDtos() {
    }

    public record BalanceChangeRequest(String accountNumber, BigDecimal amount, String reference) {
    }

    public record BalanceChangeResponse(
            String accountNumber,
            BigDecimal newBalance,
            Long ownerUserId,
            String ownerName) {
    }
}
