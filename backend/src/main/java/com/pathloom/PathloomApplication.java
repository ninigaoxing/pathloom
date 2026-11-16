package com.pathloom;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EnableTransactionManagement
@MapperScan("com.pathloom.mapper")
public class PathloomApplication {

    public static void main(String[] args) {
        SpringApplication.run(PathloomApplication.class, args);
    }
}
