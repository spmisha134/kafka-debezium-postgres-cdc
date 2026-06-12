package com.solly.transaction.service.messaging.publisher;

import com.solly.transaction.service.model.event.TransactionEventType;
import com.solly.transaction.service.model.event.TransactionStatus;
import com.solly.transaction.service.model.event.UserTransactionEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionEventKeyResolverTest {

    private final TransactionEventKeyResolver resolver = new TransactionEventKeyResolver();

    @Test
    void resolvesUserTransactionEventKeyFromTransactionId() {
        assertThat(resolver.resolveKey(userTransactionEvent())).isEqualTo("txn_10001");
    }

    @Test
    void rejectsUnsupportedPayloads() {
        Object unsupportedPayload = new Object();

        assertThatThrownBy(() -> resolver.resolveKey(unsupportedPayload))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining(unsupportedPayload.getClass().getName());
    }

    private UserTransactionEvent userTransactionEvent() {
        return new UserTransactionEvent(
            "txn_10001",
            "user_42",
            "acct_987",
            "merchant_123",
            TransactionEventType.TRANSACTION_CREATED,
            TransactionStatus.PENDING,
            1299,
            "USD",
            "US",
            12,
            Instant.parse("2026-05-25T10:15:30Z")
        );
    }
}
