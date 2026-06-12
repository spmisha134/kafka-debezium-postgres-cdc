package com.solly.transaction.audit.config;

import com.solly.transaction.audit.consumer.TransactionAuditConsumer;
import com.solly.transaction.audit.model.TransactionAuditRecord;
import com.solly.transaction.audit.model.TransactionEventMetadata;
import com.solly.transaction.audit.model.UserTransactionEvent;
import com.solly.transaction.audit.service.TransactionAuditService;
import io.confluent.kafka.serializers.AbstractKafkaSchemaSerDeConfig;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaDeserializer;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaDeserializerConfig;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaConsumerConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withUserConfiguration(
            KafkaConfig.class,
            JacksonConfig.class,
            TransactionEventConsumerConfig.class,
            TransactionAuditConsumer.class,
            TestAuditServiceConfig.class,
            TestConfigurationPropertiesScan.class
        )
        .withPropertyValues(
            "spring.kafka.listener.auto-startup=false",
            "kafka.applicationId=transaction-audit-service",
            "kafka.bootstrapServers=localhost:9092",
            "kafka.schemaRegistry.url=http://localhost:8081",
            "kafka.settings.autoOffsetResetDefault=earliest",
            "kafka.topics.auditEvents=transaction.audit.events.v1",
            "kafka.topics.groupId=transaction-audit-service-v1"
        );

    @Test
    void bindsKafkaPropertiesAndCreatesConsumerBeans() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(KafkaProperties.class);
            assertThat(context).hasSingleBean(ConsumerFactory.class);
            assertThat(context).hasSingleBean(ConcurrentKafkaListenerContainerFactory.class);

            KafkaProperties kafkaProperties = context.getBean(KafkaProperties.class);
            assertThat(kafkaProperties.applicationId()).isEqualTo("transaction-audit-service");
            assertThat(kafkaProperties.bootstrapServers()).isEqualTo("localhost:9092");
            assertThat(kafkaProperties.schemaRegistry().url()).isEqualTo("http://localhost:8081");
            assertThat(kafkaProperties.settings().autoOffsetResetDefault()).isEqualTo("earliest");
            assertThat(kafkaProperties.topics().auditEvents()).isEqualTo("transaction.audit.events.v1");
        });
    }

    @Test
    void consumerPropertiesContainSchemaRegistryAndDeserializerDefaults() {
        KafkaProperties kafkaProperties = kafkaProperties(
            "localhost:9092",
            new KafkaProperties.SchemaRegistry("http://localhost:8081", null, null),
            new KafkaProperties.Security("SASL_SSL", "PLAIN", null, null),
            new KafkaProperties.Settings("earliest"),
            new KafkaProperties.Topics("transaction.audit.events.v1", "transaction-audit-service-v1", 3, (short) 1, 604800000L)
        );
        KafkaConfig kafkaConfig = new KafkaConfig(kafkaProperties);

        Map<String, Object> properties = kafkaConfig.consumerProperties();

        assertThat(properties)
            .containsEntry(CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092")
            .containsEntry(AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG, "http://localhost:8081")
            .containsEntry(AbstractKafkaSchemaSerDeConfig.AUTO_REGISTER_SCHEMAS, false)
            .containsEntry(AbstractKafkaSchemaSerDeConfig.USE_LATEST_VERSION, true)
            .containsEntry(AbstractKafkaSchemaSerDeConfig.LATEST_COMPATIBILITY_STRICT, false)
            .containsEntry(ConsumerConfig.GROUP_ID_CONFIG, "transaction-audit-service-v1")
            .containsEntry(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
            .containsEntry(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class)
            .containsEntry(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, KafkaJsonSchemaDeserializer.class)
            .containsEntry(KafkaJsonSchemaDeserializerConfig.JSON_VALUE_TYPE, UserTransactionEvent.class.getName());
    }

    @Test
    void commonPropertiesIncludeCredentialsOnlyWhenConfigured() {
        KafkaConfig kafkaConfig = new KafkaConfig(
            kafkaProperties(
                "broker:9092",
                new KafkaProperties.SchemaRegistry("https://schema-registry", "schema-key", "schema-secret"),
                new KafkaProperties.Security("SASL_SSL", "PLAIN", "kafka-key", "kafka-secret"),
                new KafkaProperties.Settings("latest"),
                new KafkaProperties.Topics("transaction.audit.events.v1", "audit-group", 1, (short) 1, 1000L)
            )
        );

        assertThat(kafkaConfig.commonProperties())
            .containsEntry(AbstractKafkaSchemaSerDeConfig.BASIC_AUTH_CREDENTIALS_SOURCE, "USER_INFO")
            .containsEntry(AbstractKafkaSchemaSerDeConfig.USER_INFO_CONFIG, "schema-key:schema-secret")
            .containsEntry(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, "SASL_SSL")
            .containsEntry(SaslConfigs.SASL_MECHANISM, "PLAIN");
        assertThat(kafkaConfig.commonProperties().get(SaslConfigs.SASL_JAAS_CONFIG).toString())
            .contains("username=\"kafka-key\"")
            .contains("password=\"kafka-secret\"");
    }

    @Test
    void commonPropertiesSkipCredentialsWhenSecretsAreBlank() {
        KafkaConfig kafkaConfig = new KafkaConfig(
            kafkaProperties(
                "localhost:9092",
                new KafkaProperties.SchemaRegistry("http://localhost:8081", "", ""),
                new KafkaProperties.Security("SASL_SSL", "PLAIN", "", ""),
                new KafkaProperties.Settings("earliest"),
                new KafkaProperties.Topics("transaction.audit.events.v1", "audit-group", 3, (short) 1, 604800000L)
            )
        );

        assertThat(kafkaConfig.commonProperties())
            .doesNotContainKey(AbstractKafkaSchemaSerDeConfig.BASIC_AUTH_CREDENTIALS_SOURCE)
            .doesNotContainKey(AbstractKafkaSchemaSerDeConfig.USER_INFO_CONFIG)
            .doesNotContainKey(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG)
            .doesNotContainKey(SaslConfigs.SASL_MECHANISM)
            .doesNotContainKey(SaslConfigs.SASL_JAAS_CONFIG);
    }

    private KafkaProperties kafkaProperties(
        String bootstrapServers,
        KafkaProperties.SchemaRegistry schemaRegistry,
        KafkaProperties.Security security,
        KafkaProperties.Settings settings,
        KafkaProperties.Topics topics
    ) {
        return new KafkaProperties("transaction-audit-service", bootstrapServers, schemaRegistry, security, settings, topics);
    }

    @Configuration
    @ConfigurationPropertiesScan(basePackageClasses = KafkaProperties.class)
    @EnableConfigurationProperties(org.springframework.boot.kafka.autoconfigure.KafkaProperties.class)
    static class TestConfigurationPropertiesScan {
    }

    @Configuration
    static class TestAuditServiceConfig {

        @Bean
        TransactionAuditService transactionAuditService() {
            return new TransactionAuditService() {
                @Override
                public TransactionAuditRecord audit(
                    TransactionEventMetadata metadata,
                    UserTransactionEvent transactionEvent
                ) {
                    return null;
                }
            };
        }
    }
}
