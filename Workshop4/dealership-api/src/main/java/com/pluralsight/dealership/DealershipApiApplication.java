package com.pluralsight.dealership;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class DealershipApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(DealershipApiApplication.class, args);
    }

    /** "Today" for contracts without a date; tests swap in a fixed clock. */
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
