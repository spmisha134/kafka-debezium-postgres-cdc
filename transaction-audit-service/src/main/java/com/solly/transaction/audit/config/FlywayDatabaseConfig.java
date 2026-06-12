package com.solly.transaction.audit.config;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

@Configuration
@ConditionalOnProperty("spring.datasource.url")
public class FlywayDatabaseConfig {

    @Bean
    FlywayMigrationStrategy flywayMigrationStrategy(
        @Value("${spring.datasource.url}") String url,
        @Value("${spring.datasource.username}") String username,
        @Value("${spring.datasource.password}") String password,
        @Value("${spring.datasource.name}") String databaseName
    ) {
        return (Flyway flyway) -> {
            createDatabaseIfNotExists(url, username, password, databaseName);
            flyway.migrate();
        };
    }

    private void createDatabaseIfNotExists(String url, String username, String password, String databaseName) {
        String serverUrl = url.substring(0, url.lastIndexOf('/')) + "/postgres";
        SingleConnectionDataSource dataSource = new SingleConnectionDataSource(serverUrl, username, password, false);
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

        Boolean exists = jdbcTemplate.queryForObject(
            "select exists(select datname from pg_catalog.pg_database where lower(datname) = lower(?))",
            Boolean.class,
            databaseName
        );
        if (Boolean.FALSE.equals(exists)) {
            jdbcTemplate.update("create database " + databaseName);
        }
    }
}
