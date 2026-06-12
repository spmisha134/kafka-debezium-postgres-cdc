package com.solly.transaction.service.model.event;

public enum TransactionEventType {
    TRANSACTION_CREATED,
    TRANSACTION_AUTHORIZED,
    TRANSACTION_CAPTURED,
    TRANSACTION_SETTLED,
    TRANSACTION_FAILED,
    TRANSACTION_REFUNDED
}
