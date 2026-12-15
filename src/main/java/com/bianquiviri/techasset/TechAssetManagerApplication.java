package com.bianquiviri.techasset;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.bianquiviri.techasset", "dev.josebianco.techasset.ui"})
@EnableJpaRepositories(basePackages = "com.bianquiviri.techasset.infrastructure.persistence")
@EntityScan(basePackages = "com.bianquiviri.techasset.infrastructure.persistence")
public class TechAssetManagerApplication {

    public static void main(String[] args) {
        SpringApplication.run(TechAssetManagerApplication.class, args);
    }
}
