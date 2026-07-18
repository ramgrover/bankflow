package com.bankflow.transfer.client;

import com.bankflow.transfer.dto.BalanceChangeDtos.BalanceChangeRequest;
import com.bankflow.transfer.dto.BalanceChangeDtos.BalanceChangeResponse;
import com.bankflow.transfer.exception.BusinessException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Resilience boundary around the account service. Transient failures are
 * retried with backoff; sustained failure trips the circuit breaker so the
 * transfer service fails fast instead of piling up blocked requests.
 */
@Component
public class AccountGateway {

    private final AccountClient accountClient;

    public AccountGateway(AccountClient accountClient) {
        this.accountClient = accountClient;
    }

    @CircuitBreaker(name = "account-service", fallbackMethod = "balanceChangeFallback")
    @Retry(name = "account-service")
    public BalanceChangeResponse debit(BalanceChangeRequest request) {
        return accountClient.debit(request);
    }

    @CircuitBreaker(name = "account-service", fallbackMethod = "balanceChangeFallback")
    @Retry(name = "account-service")
    public BalanceChangeResponse credit(BalanceChangeRequest request) {
        return accountClient.credit(request);
    }

    /** Invoked when the circuit is open or retries are exhausted. */
    @SuppressWarnings("unused")
    private BalanceChangeResponse balanceChangeFallback(BalanceChangeRequest request, Throwable cause) {
        if (cause instanceof BusinessException businessException) {
            throw businessException;
        }
        throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                "Account service is currently unavailable — please try again shortly");
    }
}
