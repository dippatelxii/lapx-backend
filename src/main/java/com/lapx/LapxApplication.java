package com.lapx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class LapxApplication {
    public static void main(String[] args) {
        SpringApplication.run(LapxApplication.class, args);
    }
}
