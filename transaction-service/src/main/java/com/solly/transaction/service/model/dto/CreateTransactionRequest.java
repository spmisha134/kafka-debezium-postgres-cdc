package com.solly.transaction.service.model.dto;

import com.solly.transaction.service.model.event.TransactionEventType;
import com.solly.transaction.service.model.event.TransactionStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record CreateTransactionRequest(
    @NotBlank String transactionId,
    @NotBlank String userId,
    @NotBlank String accountId,
    @NotBlank String merchantId,
    @NotNull TransactionEventType eventType,
    @NotNull TransactionStatus transactionStatus,
    @Positive long amountMinor,
    @NotBlank String currency,
    @NotBlank String countryCode,
    @Min(0) @Max(100) int riskScore,
    Instant eventTime
) {
}
