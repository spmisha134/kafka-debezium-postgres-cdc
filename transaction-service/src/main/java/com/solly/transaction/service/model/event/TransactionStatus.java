package com.solly.transaction.service.model.event;

public enum TransactionStatus {
    PENDING,
    AUTHORIZED,
    CAPTURED,
    SETTLED,
    FAILED,
    REFUNDED
}
