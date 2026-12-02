package com.dao;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.web.client.RestTemplate;

/**
 * wcs
 */
@ComponentScan({"com.dao.*"})
@SpringBootApplication
public class DaoApplication {
    public static void main(String[] args) {
        //System.out.println(System.currentTimeMillis());
        try {
            SpringApplication.run(DaoApplication.class, args);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Bean
    public RestTemplate restTemplate(){
        return new RestTemplate();
    }
}