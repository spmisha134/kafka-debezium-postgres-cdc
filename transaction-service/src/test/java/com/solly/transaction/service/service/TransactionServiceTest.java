package com.solly.transaction.service.service;

import com.solly.transaction.service.mapper.TransactionEventMapper;
import com.solly.transaction.service.messaging.publisher.TransactionEventPublisher;
import com.solly.transaction.service.model.dto.CreateTransactionRequest;
import com.solly.transaction.service.model.dto.CreateTransactionResponse;
import com.solly.transaction.service.model.event.TransactionEvent;
import com.solly.transaction.service.model.event.TransactionEventType;
import com.solly.transaction.service.model.event.TransactionStatus;
import com.solly.transaction.service.model.event.UserTransactionEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionServiceTest {

    private final RecordingTransactionEventPublisher publisher = new RecordingTransactionEventPublisher();
    private final TransactionEventMapper mapper = new TransactionEventMapper();
    private final TransactionService service = new TransactionService(publisher, mapper);

    @Test
    void mapsRequestAndPublishesEvent() {
        CreateTransactionRequest request = request();

        CreateTransactionResponse response = service.createTransaction(request).join();

        assertThat(response.transactionId()).isEqualTo("txn_10001");
        assertThat(response.eventTime()).isEqualTo(request.eventTime());
        assertThat(publisher.publishedEvent.payload().transactionId()).isEqualTo("txn_10001");
    }

    private CreateTransactionRequest request() {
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
            Instant.parse("2026-05-25T10:15:30Z")
        );
    }

    private static class RecordingTransactionEventPublisher implements TransactionEventPublisher {

        private TransactionEvent<UserTransactionEvent> publishedEvent;

        @Override
        @SuppressWarnings("unchecked")
        public <T> CompletableFuture<TransactionEvent<T>> publish(TransactionEvent<T> event) {
            this.publishedEvent = (TransactionEvent<UserTransactionEvent>) event;
            return CompletableFuture.completedFuture(event);
        }
    }
}
