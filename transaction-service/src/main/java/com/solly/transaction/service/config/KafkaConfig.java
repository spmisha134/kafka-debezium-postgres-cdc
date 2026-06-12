package com.solly.transaction.service.config;

import io.confluent.kafka.serializers.AbstractKafkaSchemaSerDeConfig;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaSerializer;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaSerializerConfig;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.common.security.plain.PlainLoginModule;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class KafkaConfig {

    private final KafkaProperties kafkaProperties;

    public KafkaConfig(KafkaProperties kafkaProperties) {
        this.kafkaProperties = kafkaProperties;
    }

    public Map<String, Object> producerProperties() {
        Map<String, Object> properties = commonProperties();
        properties.put(ProducerConfig.ACKS_CONFIG, kafkaProperties.settings().producerAcksDefault());
        properties.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, kafkaProperties.settings().compressionType());
        properties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, KafkaJsonSchemaSerializer.class);
        return properties;
    }

    private Map<String, Object> commonProperties() {
        Map<String, Object> properties = new HashMap<>();
        properties.put(CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG, kafkaProperties.bootstrapServers());
        properties.put(AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG, kafkaProperties.schemaRegistry().url());
        properties.put(AbstractKafkaSchemaSerDeConfig.AUTO_REGISTER_SCHEMAS, kafkaProperties.settings().autoRegisterSchemas());
        properties.put(AbstractKafkaSchemaSerDeConfig.USE_LATEST_VERSION, true);
        properties.put(AbstractKafkaSchemaSerDeConfig.LATEST_COMPATIBILITY_STRICT, false);
        properties.put(KafkaJsonSchemaSerializerConfig.WRITE_DATES_AS_ISO8601, true);
        properties.put(KafkaJsonSchemaSerializerConfig.ONEOF_FOR_NULLABLES, true);

        if (hasText(kafkaProperties.schemaRegistry().apiKey()) && hasText(kafkaProperties.schemaRegistry().apiSecret())) {
            properties.put(AbstractKafkaSchemaSerDeConfig.BASIC_AUTH_CREDENTIALS_SOURCE, "USER_INFO");
            properties.put(
                AbstractKafkaSchemaSerDeConfig.USER_INFO_CONFIG,
                "%s:%s".formatted(kafkaProperties.schemaRegistry().apiKey(), kafkaProperties.schemaRegistry().apiSecret())
            );
        }

        if (hasText(kafkaProperties.security().apiKey()) && hasText(kafkaProperties.security().apiSecret())) {
            properties.put(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, kafkaProperties.security().protocol());
            properties.put(SaslConfigs.SASL_MECHANISM, kafkaProperties.security().mechanism());
            properties.put(
                SaslConfigs.SASL_JAAS_CONFIG,
                "%s required username=\"%s\" password=\"%s\";"
                    .formatted(
                        PlainLoginModule.class.getName(),
                        kafkaProperties.security().apiKey(),
                        kafkaProperties.security().apiSecret()
                    )
            );
        }
        return properties;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
