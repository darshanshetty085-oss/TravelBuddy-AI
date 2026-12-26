package com.travelbuddy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class TouristGuideApplication {

    public static void main(String[] args) {
        SpringApplication.run(TouristGuideApplication.class, args);
    }
}
