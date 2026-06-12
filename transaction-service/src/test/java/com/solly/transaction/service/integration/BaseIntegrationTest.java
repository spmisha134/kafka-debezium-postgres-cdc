package com.solly.transaction.service.integration;

import com.solly.transaction.service.TransactionServiceApplication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.Container;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;

@Testcontainers
public abstract class BaseIntegrationTest {

    private static final Logger logger = LoggerFactory.getLogger(BaseIntegrationTest.class);
    static final KafkaContainer kafkaContainer;
    static final SchemaRegistryContainer schemaRegistryContainer;

    static {
        Network network = Network.newNetwork();

        kafkaContainer = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.4.0"))
            .withNetwork(network)
            .withNetworkAliases("broker")
            .withLogConsumer(new Slf4jLogConsumer(logger))
            .withListener(() -> "broker:29092");
        kafkaContainer.start();

        schemaRegistryContainer = new SchemaRegistryContainer()
            .withNetwork(network)
            .withLogConsumer(new Slf4jLogConsumer(logger));
        schemaRegistryContainer.start();
    }

    @DynamicPropertySource
    static void kafkaConfig(DynamicPropertyRegistry registry) {
        createKafkaTopics(TransactionServiceApplication.AUDIT_EVENTS_TOPIC);

        registry.add("kafka.bootstrapServers", kafkaContainer::getBootstrapServers);
        registry.add(
            "kafka.schemaRegistry.url",
            () -> "http://" + schemaRegistryContainer.getHost() + ":" + schemaRegistryContainer.getFirstMappedPort()
        );
        registry.add("kafka.settings.autoRegisterSchemas", () -> "true");
    }

    protected static String schemaRegistryUrl() {
        return "http://" + schemaRegistryContainer.getHost() + ":" + schemaRegistryContainer.getFirstMappedPort();
    }

    private static void createKafkaTopics(String... topicNames) {
        for (String topic : topicNames) {
            try {
                String command = String.format(
                    "/usr/bin/kafka-topics --create --if-not-exists --replication-factor 1 --partitions 1 --topic %s --bootstrap-server localhost:9092",
                    topic
                );
                Container.ExecResult result = kafkaContainer.execInContainer("/bin/sh", "-c", command);
                if (result.getExitCode() == 0) {
                    logger.info("Created Kafka topic '{}'", topic);
                } else {
                    logger.warn("Kafka topic '{}' creation returned non-zero exit code: {}", topic, result.getStderr());
                }
            } catch (IOException | InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Failed to create Kafka topic: " + topic, e);
            }
        }
    }
}
