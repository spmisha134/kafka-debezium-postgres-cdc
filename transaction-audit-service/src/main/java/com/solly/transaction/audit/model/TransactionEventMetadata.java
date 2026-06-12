package com.solly.transaction.audit.model;

import java.time.Instant;

public record TransactionEventMetadata(
    String eventId,
    Instant eventTime,
    Instant ingestedAt
) {
}
