package com.bankflow.account.controller;

import com.bankflow.account.dto.BalanceChangeDtos.BalanceChangeRequest;
import com.bankflow.account.dto.BalanceChangeDtos.BalanceChangeResponse;
import com.bankflow.account.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Service-to-service endpoints consumed by the transfer service. Not exposed
 * through the API gateway: no /internal route is registered there, so these
 * are reachable only inside the service network.
 */
@RestController
@RequestMapping("/internal/accounts")
@Tag(name = "Internal", description = "Balance mutations for the transfer saga (service-to-service only)")
public class InternalAccountController {

    private final AccountService accountService;

    public InternalAccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/debit")
    @Operation(summary = "Debit an account, rejecting on insufficient funds")
    public BalanceChangeResponse debit(@Valid @RequestBody BalanceChangeRequest request) {
        return accountService.debit(request);
    }

    @PostMapping("/credit")
    @Operation(summary = "Credit an account")
    public BalanceChangeResponse credit(@Valid @RequestBody BalanceChangeRequest request) {
        return accountService.credit(request);
    }
}
