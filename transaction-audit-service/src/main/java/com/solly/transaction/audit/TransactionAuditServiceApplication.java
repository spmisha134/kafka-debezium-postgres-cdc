package com.solly.transaction.audit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TransactionAuditServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(TransactionAuditServiceApplication.class, args);
	}

}
