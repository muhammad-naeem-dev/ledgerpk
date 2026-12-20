package com.ledgerpk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling   // turns on @Scheduled jobs, such as the nightly reconciliation
public class LedgerpkApplication {

    public static void main(String[] args) {
        SpringApplication.run(LedgerpkApplication.class, args);
    }
}