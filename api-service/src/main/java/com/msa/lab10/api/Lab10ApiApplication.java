package com.msa.lab10.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class Lab10ApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(Lab10ApiApplication.class, args);
    }
}
