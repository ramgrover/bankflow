package com.bankflow.account;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Account service — owns users, authentication (JWT issuance) and bank
 * accounts. Balance reads are cached in Redis; balance mutations are exposed
 * only on internal endpoints consumed by the transfer service.
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableCaching
public class AccountServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AccountServiceApplication.class, args);
    }
}
