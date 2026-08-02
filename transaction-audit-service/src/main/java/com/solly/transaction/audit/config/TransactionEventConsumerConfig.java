package com.solly.transaction.audit.config;

import com.solly.transaction.audit.model.UserTransactionEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;

@Configuration
public class TransactionEventConsumerConfig {

    @Bean
    ConsumerFactory<String, UserTransactionEvent> transactionEventConsumerFactory(
        KafkaConfig kafkaConfig
    ) {
        return new DefaultKafkaConsumerFactory<>(kafkaConfig.consumerProperties());
    }

    @Bean
    ConcurrentKafkaListenerContainerFactory<String, UserTransactionEvent> kafkaListenerContainerFactory(
        ConsumerFactory<String, UserTransactionEvent> transactionEventConsumerFactory,
        org.springframework.boot.kafka.autoconfigure.KafkaProperties springKafkaProperties
    ) {
        ConcurrentKafkaListenerContainerFactory<String, UserTransactionEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(transactionEventConsumerFactory);
        factory.setAutoStartup(springKafkaProperties.getListener().isAutoStartup());
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
        return factory;
    }
}
