package com.repairshop.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI repairShopOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Repair Shop Manager API")
                        .version("1.0.0")
                        .description("API for customers, vehicles, repair jobs, and repair estimates."));
    }
}
