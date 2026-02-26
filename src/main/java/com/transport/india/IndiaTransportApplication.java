package com.transport.india;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class IndiaTransportApplication {

    public static void main(String[] args) {
        SpringApplication.run(IndiaTransportApplication.class, args);
    }
}
