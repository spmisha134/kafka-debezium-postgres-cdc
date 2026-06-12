package com.solly.transaction.service.config;

import io.confluent.kafka.serializers.AbstractKafkaSchemaSerDeConfig;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaSerializer;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaSerializerConfig;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withUserConfiguration(KafkaConfig.class, TransactionEventPublisherConfig.class, TestConfigurationPropertiesScan.class)
        .withPropertyValues(
            "kafka.applicationId=transaction-service",
            "kafka.bootstrapServers=localhost:9092",
            "kafka.schemaRegistry.url=http://localhost:8081",
            "kafka.settings.producerAcksDefault=all",
            "kafka.settings.compressionType=lz4",
            "kafka.settings.autoRegisterSchemas=false"
        );

    @Test
    void bindsKafkaPropertiesAndCreatesProducerBeans() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(KafkaProperties.class);
            assertThat(context).hasSingleBean(ProducerFactory.class);
            assertThat(context).hasSingleBean(KafkaTemplate.class);

            KafkaProperties kafkaProperties = context.getBean(KafkaProperties.class);
            assertThat(kafkaProperties.applicationId()).isEqualTo("transaction-service");
            assertThat(kafkaProperties.bootstrapServers()).isEqualTo("localhost:9092");
            assertThat(kafkaProperties.schemaRegistry().url()).isEqualTo("http://localhost:8081");
            assertThat(kafkaProperties.settings().compressionType()).isEqualTo("lz4");
        });
    }

    @Test
    void producerPropertiesContainSchemaRegistryAndSerializerDefaults() {
        KafkaConfig kafkaConfig = new KafkaConfig(
            new KafkaProperties(
                "transaction-service",
                "localhost:9092",
                new KafkaProperties.SchemaRegistry("http://localhost:8081", null, null),
                new KafkaProperties.Security("SASL_SSL", "PLAIN", null, null),
                new KafkaProperties.Settings("all", "lz4", false)
            )
        );

        Map<String, Object> properties = kafkaConfig.producerProperties();

        assertThat(properties)
            .containsEntry(CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092")
            .containsEntry(AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG, "http://localhost:8081")
            .containsEntry(AbstractKafkaSchemaSerDeConfig.AUTO_REGISTER_SCHEMAS, false)
            .containsEntry(AbstractKafkaSchemaSerDeConfig.USE_LATEST_VERSION, true)
            .containsEntry(AbstractKafkaSchemaSerDeConfig.LATEST_COMPATIBILITY_STRICT, false)
            .containsEntry(KafkaJsonSchemaSerializerConfig.WRITE_DATES_AS_ISO8601, true)
            .containsEntry(KafkaJsonSchemaSerializerConfig.ONEOF_FOR_NULLABLES, true)
            .containsEntry(ProducerConfig.ACKS_CONFIG, "all")
            .containsEntry(ProducerConfig.COMPRESSION_TYPE_CONFIG, "lz4")
            .containsEntry(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class)
            .containsEntry(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, KafkaJsonSchemaSerializer.class);
    }

    @Test
    void producerPropertiesIncludeCredentialsOnlyWhenConfigured() {
        KafkaConfig kafkaConfig = new KafkaConfig(
            new KafkaProperties(
                "transaction-service",
                "broker:9092",
                new KafkaProperties.SchemaRegistry("https://schema-registry", "schema-key", "schema-secret"),
                new KafkaProperties.Security("SASL_SSL", "PLAIN", "kafka-key", "kafka-secret"),
                new KafkaProperties.Settings("1", "gzip", true)
            )
        );

        Map<String, Object> properties = kafkaConfig.producerProperties();

        assertThat(properties)
            .containsEntry(AbstractKafkaSchemaSerDeConfig.BASIC_AUTH_CREDENTIALS_SOURCE, "USER_INFO")
            .containsEntry(AbstractKafkaSchemaSerDeConfig.AUTO_REGISTER_SCHEMAS, true)
            .containsEntry(AbstractKafkaSchemaSerDeConfig.USER_INFO_CONFIG, "schema-key:schema-secret")
            .containsEntry(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, "SASL_SSL")
            .containsEntry(SaslConfigs.SASL_MECHANISM, "PLAIN")
            .containsEntry(ProducerConfig.ACKS_CONFIG, "1")
            .containsEntry(ProducerConfig.COMPRESSION_TYPE_CONFIG, "gzip");
        assertThat(properties.get(SaslConfigs.SASL_JAAS_CONFIG).toString())
            .contains("username=\"kafka-key\"")
            .contains("password=\"kafka-secret\"");
    }

    @Test
    void producerPropertiesSkipCredentialsWhenSecretsAreBlank() {
        KafkaConfig kafkaConfig = new KafkaConfig(
            new KafkaProperties(
                "transaction-service",
                "localhost:9092",
                new KafkaProperties.SchemaRegistry("http://localhost:8081", "", ""),
                new KafkaProperties.Security("SASL_SSL", "PLAIN", "", ""),
                new KafkaProperties.Settings("all", "lz4", false)
            )
        );

        assertThat(kafkaConfig.producerProperties())
            .doesNotContainKey(AbstractKafkaSchemaSerDeConfig.BASIC_AUTH_CREDENTIALS_SOURCE)
            .doesNotContainKey(AbstractKafkaSchemaSerDeConfig.USER_INFO_CONFIG)
            .doesNotContainKey(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG)
            .doesNotContainKey(SaslConfigs.SASL_MECHANISM)
            .doesNotContainKey(SaslConfigs.SASL_JAAS_CONFIG);
    }

    @Configuration
    @ConfigurationPropertiesScan(basePackageClasses = KafkaProperties.class)
    static class TestConfigurationPropertiesScan {
    }
}
