package com.solly.transaction.audit.config;

import com.solly.transaction.audit.model.UserTransactionEvent;
import io.confluent.kafka.serializers.AbstractKafkaSchemaSerDeConfig;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaDeserializer;
import io.confluent.kafka.serializers.json.KafkaJsonSchemaDeserializerConfig;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.common.security.plain.PlainLoginModule;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class KafkaConfig {

    private final KafkaProperties kafkaProperties;

    public KafkaConfig(KafkaProperties kafkaProperties) {
        this.kafkaProperties = kafkaProperties;
    }

    public Map<String, Object> commonProperties() {
        Map<String, Object> properties = new HashMap<>();
        properties.put(CommonClientConfigs.BOOTSTRAP_SERVERS_CONFIG, kafkaProperties.bootstrapServers());
        properties.put(AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG, kafkaProperties.schemaRegistry().url());
        properties.put(AbstractKafkaSchemaSerDeConfig.AUTO_REGISTER_SCHEMAS, false);
        properties.put(AbstractKafkaSchemaSerDeConfig.USE_LATEST_VERSION, true);
        properties.put(AbstractKafkaSchemaSerDeConfig.LATEST_COMPATIBILITY_STRICT, false);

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

    public Map<String, Object> consumerProperties() {
        Map<String, Object> properties = commonProperties();
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, kafkaProperties.topics().groupId());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, kafkaProperties.settings().autoOffsetResetDefault());
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, KafkaJsonSchemaDeserializer.class);
        properties.put(KafkaJsonSchemaDeserializerConfig.JSON_VALUE_TYPE, UserTransactionEvent.class.getName());
        return properties;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
