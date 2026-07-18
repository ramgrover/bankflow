package com.bankflow.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * API gateway — the single public entry point to the platform.
 *
 * Responsibilities:
 *  - route requests to microservices resolved via Eureka (client-side load balancing)
 *  - authenticate requests by validating JWTs before they reach any service
 *  - rate-limit clients using a Redis-backed token bucket
 */
@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
