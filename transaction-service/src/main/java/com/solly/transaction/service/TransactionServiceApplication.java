package com.solly.transaction.service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TransactionServiceApplication {

	public static final String AUDIT_EVENTS_TOPIC = "transaction.audit.events.v1";
	public static final String ANALYTICS_EVENTS_TOPIC = "transaction.analytics.events.v1";

	public static void main(String[] args) {
		SpringApplication.run(TransactionServiceApplication.class, args);
	}

}
