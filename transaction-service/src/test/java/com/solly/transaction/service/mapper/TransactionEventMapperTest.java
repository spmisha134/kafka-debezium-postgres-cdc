package com.solly.transaction.service.mapper;

import com.solly.transaction.service.model.dto.CreateTransactionRequest;
import com.solly.transaction.service.model.dto.CreateTransactionResponse;
import com.solly.transaction.service.model.event.TransactionEvent;
import com.solly.transaction.service.model.event.TransactionEventType;
import com.solly.transaction.service.model.event.TransactionStatus;
import com.solly.transaction.service.model.event.UserTransactionEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionEventMapperTest {

    private final TransactionEventMapper mapper = new TransactionEventMapper();

    @Test
    void mapsCreateRequestToTransactionEvent() {
        Instant eventTime = Instant.parse("2026-05-25T10:15:30Z");
        CreateTransactionRequest request = request(eventTime);

        TransactionEvent<UserTransactionEvent> event = mapper.toTransactionEvent(request);

        assertThat(event.metadata().eventId()).isNotBlank();
        assertThat(event.metadata().eventTime()).isEqualTo(eventTime);
        assertThat(event.metadata().ingestedAt()).isNotNull();
        assertThat(event.payload())
            .extracting(
                UserTransactionEvent::transactionId,
                UserTransactionEvent::userId,
                UserTransactionEvent::accountId,
                UserTransactionEvent::merchantId,
                UserTransactionEvent::eventType,
                UserTransactionEvent::transactionStatus,
                UserTransactionEvent::amountMinor,
                UserTransactionEvent::currency,
                UserTransactionEvent::countryCode,
                UserTransactionEvent::riskScore,
                UserTransactionEvent::eventTime
            )
            .containsExactly(
                "txn_10001",
                "user_42",
                "acct_987",
                "merchant_123",
                TransactionEventType.TRANSACTION_CREATED,
                TransactionStatus.PENDING,
                1299L,
                "USD",
                "US",
                12,
                eventTime
            );
    }

    @Test
    void mapsTransactionEventToCreateResponse() {
        Instant eventTime = Instant.parse("2026-05-25T10:15:30Z");
        TransactionEvent<UserTransactionEvent> event = mapper.toTransactionEvent(request(eventTime));

        CreateTransactionResponse response = mapper.toCreateTransactionResponse(event);

        assertThat(response.eventId()).isEqualTo(event.metadata().eventId());
        assertThat(response.transactionId()).isEqualTo("txn_10001");
        assertThat(response.eventType()).isEqualTo(TransactionEventType.TRANSACTION_CREATED);
        assertThat(response.transactionStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(response.eventTime()).isEqualTo(eventTime);
        assertThat(response.ingestedAt()).isEqualTo(event.metadata().ingestedAt());
    }

    private CreateTransactionRequest request(Instant eventTime) {
        return new CreateTransactionRequest(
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
            eventTime
        );
    }
}
