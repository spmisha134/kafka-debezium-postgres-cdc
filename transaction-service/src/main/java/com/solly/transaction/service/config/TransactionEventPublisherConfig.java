package com.solly.transaction.service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

@Configuration
public class TransactionEventPublisherConfig {

    @Bean
    ProducerFactory<String, Object> transactionProducerFactory(KafkaConfig kafkaConfig) {
        return new DefaultKafkaProducerFactory<>(kafkaConfig.producerProperties());
    }

    @Bean
    KafkaTemplate<String, Object> transactionKafkaTemplate(ProducerFactory<String, Object> transactionProducerFactory) {
        return new KafkaTemplate<>(transactionProducerFactory);
    }
}
