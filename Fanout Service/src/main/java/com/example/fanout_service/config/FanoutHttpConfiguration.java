package com.example.fanout_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class FanoutHttpConfiguration {
    @Bean
    RestClient.Builder fanoutRestClientBuilder() {
        return RestClient.builder();
    }
}
