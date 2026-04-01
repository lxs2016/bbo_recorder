package com.example.bbo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BboApplication {

    public static void main(String[] args) {
        SpringApplication.run(BboApplication.class, args);
    }
}
