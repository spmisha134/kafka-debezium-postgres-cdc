package com.solly.transaction.service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "kafka")
public record KafkaProperties(
    String applicationId,
    String bootstrapServers,
    SchemaRegistry schemaRegistry,
    Security security,
    Settings settings
) {

    public KafkaProperties {
        schemaRegistry = schemaRegistry != null ? schemaRegistry : new SchemaRegistry(null, null, null);
        security = security != null ? security : new Security(null, null, null, null);
        settings = settings != null ? settings : new Settings("all", "lz4", false);
    }

    public record SchemaRegistry(
        String url,
        String apiKey,
        String apiSecret
    ) {
    }

    public record Security(
        String protocol,
        String mechanism,
        String apiKey,
        String apiSecret
    ) {
    }

    public record Settings(
        String producerAcksDefault,
        String compressionType,
        boolean autoRegisterSchemas
    ) {
    }
}
