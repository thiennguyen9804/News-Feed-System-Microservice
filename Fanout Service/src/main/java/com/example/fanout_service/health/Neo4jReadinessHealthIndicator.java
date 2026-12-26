package com.example.fanout_service.health;

import org.neo4j.driver.Driver;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("fanoutNeo4j")
public class Neo4jReadinessHealthIndicator implements HealthIndicator {
    private final Driver driver;

    public Neo4jReadinessHealthIndicator(Driver driver) {
        this.driver = driver;
    }

    @Override
    public Health health() {
        try {
            driver.verifyConnectivity();
            return Health.up().withDetail("graph", "connected").build();
        } catch (Exception exception) {
            return Health.down(exception).withDetail("graph", "unavailable").build();
        }
    }
}
