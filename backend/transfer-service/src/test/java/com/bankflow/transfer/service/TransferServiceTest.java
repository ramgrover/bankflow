package com.bankflow.transfer.service;

import com.bankflow.transfer.client.AccountGateway;
import com.bankflow.transfer.dto.BalanceChangeDtos.BalanceChangeRequest;
import com.bankflow.transfer.dto.BalanceChangeDtos.BalanceChangeResponse;
import com.bankflow.transfer.dto.TransferDtos.TransferRequest;
import com.bankflow.transfer.dto.TransferDtos.TransferResponse;
import com.bankflow.transfer.entity.Transfer;
import com.bankflow.transfer.entity.TransferStatus;
import com.bankflow.transfer.exception.BusinessException;
import com.bankflow.transfer.messaging.TransferEvent;
import com.bankflow.transfer.messaging.TransferEventPublisher;
import com.bankflow.transfer.repository.TransferRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    private static final Long SENDER = 1L;
    private static final BigDecimal AMOUNT = new BigDecimal("250.00");

    @Mock
    private AccountGateway accountGateway;

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private TransferEventPublisher eventPublisher;

    @InjectMocks
    private TransferService transferService;

    private final TransferRequest request =
            new TransferRequest("BF0000000001", "BF0000000002", AMOUNT, "Rent");

    @Test
    void successfulTransferDebitsCreditsAndPublishesEvent() {
        when(accountGateway.debit(any())).thenReturn(
                new BalanceChangeResponse("BF0000000001", new BigDecimal("750.00"), SENDER, "Jane"));
        when(accountGateway.credit(any())).thenReturn(
                new BalanceChangeResponse("BF0000000002", new BigDecimal("1250.00"), 2L, "John"));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(inv -> inv.getArgument(0));

        TransferResponse response = transferService.execute(SENDER, request);

        assertThat(response.status()).isEqualTo("COMPLETED");
        assertThat(response.recipientName()).isEqualTo("John");

        ArgumentCaptor<TransferEvent> event = ArgumentCaptor.forClass(TransferEvent.class);
        verify(eventPublisher).publish(event.capture());
        assertThat(event.getValue().recipientUserId()).isEqualTo(2L);
        assertThat(event.getValue().amount()).isEqualByComparingTo(AMOUNT);
    }

    @Test
    void failedCreditTriggersCompensatingCreditOnSource() {
        when(accountGateway.debit(any())).thenReturn(
                new BalanceChangeResponse("BF0000000001", new BigDecimal("750.00"), SENDER, "Jane"));
        when(accountGateway.credit(argThat(r -> r != null && r.accountNumber().equals("BF0000000002"))))
                .thenThrow(new BusinessException(HttpStatus.NOT_FOUND, "Account BF0000000002 not found"));

        assertThatThrownBy(() -> transferService.execute(SENDER, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Funds were returned");

        // Compensation must credit the money back to the source account
        verify(accountGateway).credit(argThat(r -> r.accountNumber().equals("BF0000000001")
                && r.amount().compareTo(AMOUNT) == 0));
        verify(transferRepository).save(argThat(t -> t.getStatus() == TransferStatus.REVERSED));
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void insufficientFundsAbortsBeforeAnyCredit() {
        when(accountGateway.debit(any())).thenThrow(
                new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient funds"));

        assertThatThrownBy(() -> transferService.execute(SENDER, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Insufficient funds");

        verify(accountGateway, never()).credit(any());
        verify(transferRepository).save(argThat(t -> t.getStatus() == TransferStatus.FAILED));
    }

    @Test
    void transferFromForeignAccountIsRefusedAndRefunded() {
        when(accountGateway.debit(any())).thenReturn(
                new BalanceChangeResponse("BF0000000001", new BigDecimal("750.00"), 99L, "Someone Else"));

        assertThatThrownBy(() -> transferService.execute(SENDER, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("your own accounts");

        verify(accountGateway).credit(argThat((BalanceChangeRequest r) ->
                r.accountNumber().equals("BF0000000001")));
    }

    @Test
    void sameAccountTransferIsRejected() {
        assertThatThrownBy(() -> transferService.execute(SENDER,
                new TransferRequest("BF0000000001", "BF0000000001", AMOUNT, null)))
                .isInstanceOf(BusinessException.class);

        verify(accountGateway, never()).debit(any());
    }
}
