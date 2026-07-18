package com.bankflow.transfer.entity;

public enum TransferStatus {
    COMPLETED,
    /** Debit succeeded but credit failed; the debit was compensated. */
    REVERSED,
    FAILED
}
