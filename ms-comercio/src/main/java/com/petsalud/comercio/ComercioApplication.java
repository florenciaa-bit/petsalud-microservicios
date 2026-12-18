package com.petsalud.comercio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de comercio. Puerto 8083, base de datos petsalud_comercio. */
@SpringBootApplication(scanBasePackages = {"com.petsalud.comercio", "com.petsalud.common"})
public class ComercioApplication {

    public static void main(String[] args) {
        SpringApplication.run(ComercioApplication.class, args);
    }
}
