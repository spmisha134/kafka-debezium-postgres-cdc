package com.solly.transaction.audit.model;

import java.time.Instant;

public record TransactionAuditRecord(
    String eventId,
    String transactionId,
    String userId,
    String accountId,
    String merchantId,
    TransactionEventType eventType,
    TransactionStatus transactionStatus,
    long amountMinor,
    String currency,
    String countryCode,
    int riskScore,
    Instant eventTime,
    Instant ingestedAt
) {
}
