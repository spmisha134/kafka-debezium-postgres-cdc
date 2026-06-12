package com.solly.transaction.service.model.dto;

import com.solly.transaction.service.model.event.TransactionEventType;
import com.solly.transaction.service.model.event.TransactionStatus;

import java.time.Instant;

public record CreateTransactionResponse(
    String eventId,
    String transactionId,
    TransactionEventType eventType,
    TransactionStatus transactionStatus,
    Instant eventTime,
    Instant ingestedAt
) {
}
