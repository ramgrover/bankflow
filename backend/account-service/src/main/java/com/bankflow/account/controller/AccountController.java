package com.bankflow.account.controller;

import com.bankflow.account.dto.AccountResponse;
import com.bankflow.account.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Accounts", description = "Account and balance queries for the authenticated user")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    @Operation(summary = "List the authenticated user's accounts")
    public List<AccountResponse> myAccounts(@RequestHeader("X-User-Id") Long userId) {
        return accountService.getAccountsForUser(userId);
    }

    @GetMapping("/{accountNumber}")
    @Operation(summary = "Look up a single account (Redis-cached)")
    public AccountResponse byNumber(@PathVariable String accountNumber) {
        return accountService.getByAccountNumber(accountNumber);
    }
}
