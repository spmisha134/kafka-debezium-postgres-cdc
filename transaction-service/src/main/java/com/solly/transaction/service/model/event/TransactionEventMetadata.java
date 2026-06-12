package com.solly.transaction.service.model.event;

import java.time.Instant;

public record TransactionEventMetadata(
    String eventId,
    Instant eventTime,
    Instant ingestedAt
) {
}
