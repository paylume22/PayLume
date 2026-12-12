package com.paylume.hr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import com.paylume.hr.persistence.JdbcRepositoryRegistrar;

@SpringBootApplication
@Import(JdbcRepositoryRegistrar.class)
public class PayLumeApplication {
    public static void main(String[] args) {
        SpringApplication.run(PayLumeApplication.class, args);
    }
}
