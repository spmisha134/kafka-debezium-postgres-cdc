package com.solly.transaction.service.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.solly.transaction.service.mapper.TransactionEventMapper;
import com.solly.transaction.service.model.dto.CreateTransactionRequest;
import com.solly.transaction.service.model.event.TransactionEvent;
import com.solly.transaction.service.model.event.TransactionEventType;
import com.solly.transaction.service.model.event.TransactionStatus;
import com.solly.transaction.service.model.event.UserTransactionEvent;
import com.solly.transaction.service.messaging.publisher.TransactionEventPublisher;
import com.solly.transaction.service.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TransactionControllerTest {

    private final RecordingTransactionEventPublisher publisher = new RecordingTransactionEventPublisher();
    private final TransactionEventMapper transactionEventMapper = new TransactionEventMapper();
    private final TransactionService transactionService = new TransactionService(publisher, transactionEventMapper);
    private final ObjectMapper objectMapper = JsonMapper.builder()
        .addModule(new JavaTimeModule())
        .build();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
            .standaloneSetup(new TransactionController(transactionService))
            .setValidator(validator)
            .build();
    }

    @Test
    void acceptsValidCreateTransactionRequest() throws Exception {
        CreateTransactionRequest request = request(1299, 12);

        var result = mockMvc.perform(
                post("/api/transactions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            ).andReturn();

        mockMvc.perform(asyncDispatch(result))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.eventId").isNotEmpty())
            .andExpect(jsonPath("$.transactionId").value("txn_10001"))
            .andExpect(jsonPath("$.eventType").value("TRANSACTION_CREATED"))
            .andExpect(jsonPath("$.transactionStatus").value("PENDING"));

        assertThat(publisher.publishedEvent).isNotNull();
        assertThat(publisher.publishedEvent.payload().transactionId()).isEqualTo("txn_10001");
    }

    @Test
    void rejectsInvalidCreateTransactionRequest() throws Exception {
        CreateTransactionRequest request = request(0, 101);

        mockMvc.perform(
                post("/api/transactions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest());

        assertThat(publisher.publishedEvent).isNull();
    }

    private CreateTransactionRequest request(long amountMinor, int riskScore) {
        return new CreateTransactionRequest(
            "txn_10001",
            "user_42",
            "acct_987",
            "merchant_123",
            TransactionEventType.TRANSACTION_CREATED,
            TransactionStatus.PENDING,
            amountMinor,
            "USD",
            "US",
            riskScore,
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
