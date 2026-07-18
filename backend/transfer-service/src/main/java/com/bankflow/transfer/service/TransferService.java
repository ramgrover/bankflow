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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates transfers as a two-step saga across account-service calls:
 *
 *   1. debit the source account (rejects on insufficient funds)
 *   2. credit the destination account
 *
 * If step 2 fails after step 1 committed, a compensating credit returns the
 * money to the source account, so the system converges to a consistent state
 * even when a downstream service dies mid-transfer.
 */
@Service
public class TransferService {

    private static final Logger log = LoggerFactory.getLogger(TransferService.class);

    private final AccountGateway accountGateway;
    private final TransferRepository transferRepository;
    private final TransferEventPublisher eventPublisher;

    public TransferService(AccountGateway accountGateway,
                           TransferRepository transferRepository,
                           TransferEventPublisher eventPublisher) {
        this.accountGateway = accountGateway;
        this.transferRepository = transferRepository;
        this.eventPublisher = eventPublisher;
    }

    public TransferResponse execute(Long senderUserId, TransferRequest request) {
        if (request.fromAccount().equals(request.toAccount())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Source and destination accounts must differ");
        }

        String reference = "TRF-" + UUID.randomUUID();

        // Step 1 — debit the source. A business rejection (e.g. insufficient
        // funds) aborts before any money has moved.
        BalanceChangeResponse debit;
        try {
            debit = accountGateway.debit(
                    new BalanceChangeRequest(request.fromAccount(), request.amount(), reference));
        } catch (BusinessException e) {
            recordFailure(senderUserId, request, reference, TransferStatus.FAILED, e.getMessage());
            throw e;
        }

        if (!senderUserId.equals(debit.ownerUserId())) {
            // The debit succeeded but the caller doesn't own the account — undo it.
            accountGateway.credit(
                    new BalanceChangeRequest(request.fromAccount(), request.amount(), reference + "-C"));
            throw new BusinessException(HttpStatus.FORBIDDEN,
                    "You can only transfer from your own accounts");
        }

        // Step 2 — credit the destination; compensate the debit on failure.
        BalanceChangeResponse credit;
        try {
            credit = accountGateway.credit(
                    new BalanceChangeRequest(request.toAccount(), request.amount(), reference));
        } catch (RuntimeException e) {
            log.warn("Credit failed for {} — compensating debit on {}", reference, request.fromAccount());
            accountGateway.credit(
                    new BalanceChangeRequest(request.fromAccount(), request.amount(), reference + "-C"));
            recordFailure(senderUserId, request, reference, TransferStatus.REVERSED,
                    "Destination could not be credited — funds returned to source");
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Transfer reversed: " + rootMessage(e) + ". Funds were returned to your account.");
        }

        Transfer transfer = transferRepository.save(Transfer.builder()
                .reference(reference)
                .senderUserId(senderUserId)
                .recipientName(credit.ownerName())
                .fromAccount(request.fromAccount())
                .toAccount(request.toAccount())
                .amount(request.amount())
                .status(TransferStatus.COMPLETED)
                .description(request.description())
                .build());

        eventPublisher.publish(new TransferEvent(
                reference,
                request.fromAccount(),
                request.toAccount(),
                request.amount(),
                senderUserId,
                credit.ownerUserId(),
                debit.ownerName(),
                credit.ownerName(),
                request.description(),
                Instant.now().toString()));

        log.info("Transfer {} completed: {} -> {} ({})",
                reference, request.fromAccount(), request.toAccount(), request.amount());
        return TransferResponse.from(transfer);
    }

    public List<TransferResponse> history(Long senderUserId) {
        return transferRepository.findTop50BySenderUserIdOrderByCreatedAtDesc(senderUserId).stream()
                .map(TransferResponse::from)
                .toList();
    }

    private void recordFailure(Long senderUserId, TransferRequest request, String reference,
                               TransferStatus status, String reason) {
        try {
            transferRepository.save(Transfer.builder()
                    .reference(reference)
                    .senderUserId(senderUserId)
                    .fromAccount(request.fromAccount())
                    .toAccount(request.toAccount())
                    .amount(request.amount())
                    .status(status)
                    .description(request.description())
                    .failureReason(reason)
                    .build());
        } catch (RuntimeException e) {
            log.error("Could not record failed transfer {}", reference, e);
        }
    }

    private String rootMessage(Throwable throwable) {
        Throwable root = throwable;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getMessage() != null ? root.getMessage() : "downstream failure";
    }
}
