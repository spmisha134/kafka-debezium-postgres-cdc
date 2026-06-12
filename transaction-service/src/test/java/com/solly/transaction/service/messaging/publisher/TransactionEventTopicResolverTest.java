package com.solly.transaction.service.messaging.publisher;

import com.solly.transaction.service.TransactionServiceApplication;
import com.solly.transaction.service.model.event.TransactionEventType;
import com.solly.transaction.service.model.event.TransactionStatus;
import com.solly.transaction.service.model.event.UserTransactionEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionEventTopicResolverTest {

    private final TransactionEventTopicResolver resolver = new TransactionEventTopicResolver();

    @ParameterizedTest
    @EnumSource(TransactionEventType.class)
    void routesEveryTransactionEventTypeToAuditTopic(TransactionEventType eventType) {
        assertThat(resolver.resolveTopic(userTransactionEvent(eventType)))
            .isEqualTo(TransactionServiceApplication.AUDIT_EVENTS_TOPIC);
    }

    @Test
    void rejectsUnsupportedPayloads() {
        Object unsupportedPayload = new Object();

        assertThatThrownBy(() -> resolver.resolveTopic(unsupportedPayload))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining(unsupportedPayload.getClass().getName());
    }

    private UserTransactionEvent userTransactionEvent(TransactionEventType eventType) {
        return new UserTransactionEvent(
            "txn_10001",
            "user_42",
            "acct_987",
            "merchant_123",
            eventType,
            TransactionStatus.PENDING,
            1299,
            "USD",
            "US",
            12,
            Instant.parse("2026-05-25T10:15:30Z")
        );
    }
}
