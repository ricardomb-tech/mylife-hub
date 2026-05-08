package com.rickmartinez.mylifehub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MyLifeHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(MyLifeHubApplication.class, args);
    }
}
