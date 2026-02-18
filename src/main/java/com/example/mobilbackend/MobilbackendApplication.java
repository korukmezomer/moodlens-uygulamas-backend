package com.example.mobilbackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MobilbackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(MobilbackendApplication.class, args);
    }

}
