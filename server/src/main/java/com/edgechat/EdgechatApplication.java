package com.edgechat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class EdgechatApplication {
    public static void main(String[] args) {
        SpringApplication.run(EdgechatApplication.class, args);
    }
}
