package com.bankflow.transfer.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI transferServiceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("BankFlow Transfer Service API")
                .description("Fund transfers with saga compensation and resilient downstream calls")
                .version("1.0.0"));
    }
}
