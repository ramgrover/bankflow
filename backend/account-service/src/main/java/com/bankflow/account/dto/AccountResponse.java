package com.bankflow.account.dto;

import com.bankflow.account.entity.Account;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

public record AccountResponse(
        Long id,
        String accountNumber,
        String type,
        BigDecimal balance,
        String currency,
        Long userId,
        Instant createdAt) implements Serializable {

    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getType().name(),
                account.getBalance(),
                account.getCurrency(),
                account.getUserId(),
                account.getCreatedAt());
    }
}
