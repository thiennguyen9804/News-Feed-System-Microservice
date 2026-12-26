package com.example.fanout_service.health;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

@Component("fanoutMySql")
public class MySqlReadinessHealthIndicator implements HealthIndicator {
    private final DataSource dataSource;

    public MySqlReadinessHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Health health() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(2)
                    ? Health.up().withDetail("database", "connected").build()
                    : Health.down().withDetail("database", "connection invalid").build();
        } catch (Exception exception) {
            return Health.down(exception).withDetail("database", "unavailable").build();
        }
    }
}
