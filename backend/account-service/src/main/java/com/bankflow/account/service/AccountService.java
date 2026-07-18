package com.bankflow.account.service;

import com.bankflow.account.dto.AccountResponse;
import com.bankflow.account.dto.BalanceChangeDtos.BalanceChangeRequest;
import com.bankflow.account.dto.BalanceChangeDtos.BalanceChangeResponse;
import com.bankflow.account.entity.Account;
import com.bankflow.account.entity.AccountType;
import com.bankflow.account.exception.ApiException;
import com.bankflow.account.exception.InsufficientFundsException;
import com.bankflow.account.repository.AccountRepository;
import com.bankflow.account.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;

@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);
    private static final BigDecimal CHECKING_SEED_BALANCE = new BigDecimal("5000.00");
    private static final BigDecimal SAVINGS_SEED_BALANCE = new BigDecimal("15000.00");

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final SecureRandom random = new SecureRandom();

    public AccountService(AccountRepository accountRepository, UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }

    /** Opens the default checking + savings pair, funded with demo balances. */
    @Transactional
    public List<AccountResponse> openDefaultAccounts(Long userId) {
        Account checking = open(userId, AccountType.CHECKING, CHECKING_SEED_BALANCE);
        Account savings = open(userId, AccountType.SAVINGS, SAVINGS_SEED_BALANCE);
        return List.of(AccountResponse.from(checking), AccountResponse.from(savings));
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsForUser(Long userId) {
        return accountRepository.findByUserIdOrderByIdAsc(userId).stream()
                .map(AccountResponse::from)
                .toList();
    }

    /** Cached lookup — served from Redis until a balance change evicts it. */
    @Cacheable(cacheNames = "accounts", key = "#accountNumber")
    @Transactional(readOnly = true)
    public AccountResponse getByAccountNumber(String accountNumber) {
        log.debug("Cache miss — loading account {} from MySQL", accountNumber);
        return accountRepository.findByAccountNumber(accountNumber)
                .map(AccountResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "Account " + accountNumber + " not found"));
    }

    @CacheEvict(cacheNames = "accounts", key = "#request.accountNumber")
    @Transactional
    public BalanceChangeResponse debit(BalanceChangeRequest request) {
        Account account = lockAccount(request.accountNumber());
        if (account.getBalance().compareTo(request.amount()) < 0) {
            throw new InsufficientFundsException(account.getAccountNumber());
        }
        account.setBalance(account.getBalance().subtract(request.amount()));
        log.info("Debited {} from {} (ref {})", request.amount(), account.getAccountNumber(), request.reference());
        return toBalanceChangeResponse(account);
    }

    @CacheEvict(cacheNames = "accounts", key = "#request.accountNumber")
    @Transactional
    public BalanceChangeResponse credit(BalanceChangeRequest request) {
        Account account = lockAccount(request.accountNumber());
        account.setBalance(account.getBalance().add(request.amount()));
        log.info("Credited {} to {} (ref {})", request.amount(), account.getAccountNumber(), request.reference());
        return toBalanceChangeResponse(account);
    }

    private Account lockAccount(String accountNumber) {
        return accountRepository.findByAccountNumberForUpdate(accountNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "Account " + accountNumber + " not found"));
    }

    private BalanceChangeResponse toBalanceChangeResponse(Account account) {
        String ownerName = userRepository.findById(account.getUserId())
                .map(user -> user.getFullName())
                .orElse("Unknown");
        return new BalanceChangeResponse(
                account.getAccountNumber(), account.getBalance(), account.getUserId(), ownerName);
    }

    private Account open(Long userId, AccountType type, BigDecimal seedBalance) {
        return accountRepository.save(Account.builder()
                .accountNumber(generateAccountNumber())
                .userId(userId)
                .type(type)
                .balance(seedBalance)
                .currency("USD")
                .build());
    }

    private String generateAccountNumber() {
        String candidate;
        do {
            candidate = "BF%010d".formatted(Math.abs(random.nextLong()) % 10_000_000_000L);
        } while (accountRepository.existsByAccountNumber(candidate));
        return candidate;
    }
}
