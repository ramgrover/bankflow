package com.bankflow.transfer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Transfer service — orchestrates money movement between accounts as a
 * two-step saga (debit source, credit destination) with automatic
 * compensation, guarded by Resilience4j circuit breakers and retries.
 * Completed transfers are published to Redis for the notification service.
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class TransferServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TransferServiceApplication.class, args);
    }
}
