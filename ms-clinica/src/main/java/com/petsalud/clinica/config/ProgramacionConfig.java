package com.petsalud.clinica.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas programadas. Se desactiva en las pruebas con app.recordatorios.habilitado=false. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.recordatorios.habilitado", havingValue = "true", matchIfMissing = true)
public class ProgramacionConfig {
}
