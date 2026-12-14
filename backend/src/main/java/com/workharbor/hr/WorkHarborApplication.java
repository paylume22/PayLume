package com.workharbor.hr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import com.workharbor.hr.persistence.JdbcRepositoryRegistrar;

@SpringBootApplication
@Import(JdbcRepositoryRegistrar.class)
public class WorkHarborApplication {
    public static void main(String[] args) {
        SpringApplication.run(WorkHarborApplication.class, args);
    }
}
