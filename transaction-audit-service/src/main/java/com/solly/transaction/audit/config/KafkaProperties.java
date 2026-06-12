package com.solly.transaction.audit.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "kafka")
public record KafkaProperties(
    String applicationId,
    String bootstrapServers,
    SchemaRegistry schemaRegistry,
    Security security,
    Settings settings,
    Topics topics
) {

    public KafkaProperties {
        schemaRegistry = schemaRegistry != null ? schemaRegistry : new SchemaRegistry(null, null, null);
        security = security != null ? security : new Security(null, null, null, null);
        settings = settings != null ? settings : new Settings("earliest");
        topics = topics != null ? topics : new Topics(null, null, 3, (short) 1, 604800000L);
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
        String autoOffsetResetDefault
    ) {
    }

    public record Topics(
        String auditEvents,
        String groupId,
        int partitions,
        short replicas,
        long retentionMs
    ) {
    }
}
