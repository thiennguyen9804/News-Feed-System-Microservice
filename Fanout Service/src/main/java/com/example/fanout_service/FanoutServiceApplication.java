package com.example.fanout_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.neo4j.repository.config.EnableNeo4jRepositories;

@SpringBootApplication
@EntityScan(basePackages = "com.example.fanout_service.identity")
@EnableNeo4jRepositories(basePackages = "com.example.fanout_service.graph")
@EnableJpaRepositories(basePackages = "com.example.fanout_service.identity")
public class FanoutServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(FanoutServiceApplication.class, args);
	}

}
