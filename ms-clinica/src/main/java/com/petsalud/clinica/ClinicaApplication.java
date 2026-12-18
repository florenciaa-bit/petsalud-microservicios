package com.petsalud.clinica;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservicio de clinica. Puerto 8082, base de datos petsalud_clinica. */
@SpringBootApplication(scanBasePackages = {"com.petsalud.clinica", "com.petsalud.common"})
public class ClinicaApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClinicaApplication.class, args);
    }
}
