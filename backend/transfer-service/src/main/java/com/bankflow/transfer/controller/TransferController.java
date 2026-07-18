package com.bankflow.transfer.controller;

import com.bankflow.transfer.dto.TransferDtos.TransferRequest;
import com.bankflow.transfer.dto.TransferDtos.TransferResponse;
import com.bankflow.transfer.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transfers")
@Tag(name = "Transfers", description = "Money movement between accounts")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    @Operation(summary = "Execute a transfer (saga: debit source, credit destination, compensate on failure)")
    public ResponseEntity<TransferResponse> transfer(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody TransferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transferService.execute(userId, request));
    }

    @GetMapping
    @Operation(summary = "Recent transfers sent by the authenticated user")
    public List<TransferResponse> history(@RequestHeader("X-User-Id") Long userId) {
        return transferService.history(userId);
    }
}
