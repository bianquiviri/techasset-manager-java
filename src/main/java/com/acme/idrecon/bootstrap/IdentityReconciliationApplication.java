package com.acme.idrecon.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.acme.idrecon")
public class IdentityReconciliationApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdentityReconciliationApplication.class, args);
    }
}
