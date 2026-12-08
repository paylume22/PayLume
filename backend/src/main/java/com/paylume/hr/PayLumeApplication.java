package com.paylume.hr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PayLumeApplication {
    public static void main(String[] args) {
        SpringApplication.run(PayLumeApplication.class, args);
    }
}
