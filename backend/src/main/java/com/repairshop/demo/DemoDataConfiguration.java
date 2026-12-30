package com.repairshop.demo;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("demo")
public class DemoDataConfiguration {

    @Bean
    ApplicationRunner demoDataSeeder(DemoDataService demoDataService) {
        return args -> demoDataService.seed();
    }
}
