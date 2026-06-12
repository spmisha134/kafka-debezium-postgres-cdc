package com.solly.transaction.service.integration;

import com.solly.transaction.service.TransactionServiceApplication;
import com.solly.transaction.service.messaging.publisher.TransactionEventHeaders;
import com.solly.transaction.service.model.dto.CreateTransactionRequest;
import com.solly.transaction.service.model.dto.CreateTransactionResponse;
import com.solly.transaction.service.model.event.TransactionEventType;
import com.solly.transaction.service.model.event.TransactionStatus;
import com.solly.transaction.service.model.event.UserTransactionEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.confluent.kafka.serializers.AbstractKafkaSchemaSerDeConfig;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaDeserializer;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaDeserializerConfig;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT)
class TransactionPublishingIT extends BaseIntegrationTest {

    private final ObjectMapper objectMapper = JsonMapper.builder()
        .addModule(new JavaTimeModule())
        .build();

    @Value("${local.server.port}")
    private int port;

    @Test
    void postsTransactionAndPublishesEventToKafka() throws Exception {
        CreateTransactionRequest request = new CreateTransactionRequest(
            "txn_it_10001",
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

        HttpResponse<String> httpResponse = postTransaction(request);
        CreateTransactionResponse response = objectMapper.readValue(httpResponse.body(), CreateTransactionResponse.class);

        assertThat(httpResponse.statusCode()).isEqualTo(202);
        assertThat(response.transactionId()).isEqualTo("txn_it_10001");
        assertThat(response.eventType()).isEqualTo(TransactionEventType.TRANSACTION_CREATED);
        assertThat(response.transactionStatus()).isEqualTo(TransactionStatus.PENDING);

        ConsumerRecord<String, UserTransactionEvent> record = consumePublishedTransaction();

        assertThat(record.topic()).isEqualTo(TransactionServiceApplication.AUDIT_EVENTS_TOPIC);
        assertThat(record.key()).isEqualTo("txn_it_10001");
        assertThat(headerValue(record, TransactionEventHeaders.EVENT_ID)).isEqualTo(response.eventId());
        assertThat(headerValue(record, TransactionEventHeaders.EVENT_TIME)).isEqualTo(request.eventTime().toString());
        assertThat(headerValue(record, TransactionEventHeaders.INGESTED_AT)).isEqualTo(response.ingestedAt().toString());

        assertThat(record.value())
            .extracting(
                UserTransactionEvent::transactionId,
                UserTransactionEvent::userId,
                UserTransactionEvent::eventType,
                UserTransactionEvent::transactionStatus,
                UserTransactionEvent::amountMinor
            )
            .containsExactly(
                "txn_it_10001",
                "user_42",
                TransactionEventType.TRANSACTION_CREATED,
                TransactionStatus.PENDING,
                1299L
            );
    }

    private ConsumerRecord<String, UserTransactionEvent> consumePublishedTransaction() {
        try (KafkaConsumer<String, UserTransactionEvent> consumer = new KafkaConsumer<>(consumerProperties())) {
            consumer.subscribe(List.of(TransactionServiceApplication.AUDIT_EVENTS_TOPIC));

            long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
            while (System.nanoTime() < deadline) {
                for (ConsumerRecord<String, UserTransactionEvent> record : consumer.poll(Duration.ofMillis(500))) {
                    if ("txn_it_10001".equals(record.key())) {
                        return record;
                    }
                }
            }
        }
        throw new AssertionError("No transaction event was published to Kafka");
    }

    private String headerValue(ConsumerRecord<String, UserTransactionEvent> record, String headerName) {
        return new String(record.headers().lastHeader(headerName).value(), StandardCharsets.UTF_8);
    }

    private HttpResponse<String> postTransaction(CreateTransactionRequest request) throws IOException, InterruptedException {
        HttpRequest httpRequest = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + port + "/api/transactions"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(request)))
            .build();
        return HttpClient.newHttpClient().send(httpRequest, HttpResponse.BodyHandlers.ofString());
    }

    private Properties consumerProperties() {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers());
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "transaction-service-it-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, KafkaJsonSchemaDeserializer.class);
        properties.put(AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG, schemaRegistryUrl());
        properties.put(KafkaJsonSchemaDeserializerConfig.JSON_VALUE_TYPE, UserTransactionEvent.class.getName());
        return properties;
    }

}
