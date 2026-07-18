package com.bankflow.account.service;

import com.bankflow.account.dto.BalanceChangeDtos.BalanceChangeRequest;
import com.bankflow.account.dto.BalanceChangeDtos.BalanceChangeResponse;
import com.bankflow.account.entity.Account;
import com.bankflow.account.entity.AccountType;
import com.bankflow.account.entity.User;
import com.bankflow.account.exception.ApiException;
import com.bankflow.account.exception.InsufficientFundsException;
import com.bankflow.account.repository.AccountRepository;
import com.bankflow.account.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AccountService accountService;

    private Account account;

    @BeforeEach
    void setUp() {
        account = Account.builder()
                .id(1L)
                .accountNumber("BF0000000001")
                .userId(42L)
                .type(AccountType.CHECKING)
                .balance(new BigDecimal("100.00"))
                .currency("USD")
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void debitReducesBalance() {
        when(accountRepository.findByAccountNumberForUpdate("BF0000000001"))
                .thenReturn(Optional.of(account));
        when(userRepository.findById(42L)).thenReturn(Optional.of(
                User.builder().id(42L).fullName("Jane Doe").email("jane@x.com").passwordHash("h").build()));

        BalanceChangeResponse response = accountService.debit(
                new BalanceChangeRequest("BF0000000001", new BigDecimal("40.00"), "ref-1"));

        assertThat(response.newBalance()).isEqualByComparingTo("60.00");
        assertThat(response.ownerUserId()).isEqualTo(42L);
    }

    @Test
    void debitRejectsWhenFundsInsufficient() {
        when(accountRepository.findByAccountNumberForUpdate("BF0000000001"))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.debit(
                new BalanceChangeRequest("BF0000000001", new BigDecimal("100.01"), "ref-2")))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(account.getBalance()).isEqualByComparingTo("100.00");
    }

    @Test
    void creditIncreasesBalance() {
        when(accountRepository.findByAccountNumberForUpdate("BF0000000001"))
                .thenReturn(Optional.of(account));
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        BalanceChangeResponse response = accountService.credit(
                new BalanceChangeRequest("BF0000000001", new BigDecimal("25.50"), "ref-3"));

        assertThat(response.newBalance()).isEqualByComparingTo("125.50");
    }

    @Test
    void unknownAccountRaisesNotFound() {
        when(accountRepository.findByAccountNumberForUpdate(anyString()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.debit(
                new BalanceChangeRequest("BF9999999999", new BigDecimal("1.00"), "ref-4")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("not found");
    }
}
