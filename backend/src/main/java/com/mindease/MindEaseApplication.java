package com.mindease;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MindEaseApplication {
    public static void main(String[] args) {
        SpringApplication.run(MindEaseApplication.class, args);
    }
}
