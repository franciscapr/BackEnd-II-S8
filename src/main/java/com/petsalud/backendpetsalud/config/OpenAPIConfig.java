package com.petsalud.backendpetsalud.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenAPIConfig {

    @Bean
    public OpenAPI petsaludOpenAPI() {

        return new OpenAPI()

                .info(new Info()
                        .title("API REST PETSALUD")
                        .version("1.0.0")
                        .description(
                                "API REST para la gestión de la Clínica "
                                + "Veterinaria PETSALUD. Permite administrar "
                                + "mascotas, citas médicas, expedientes médicos, "
                                + "productos, ventas, recompensas, usuarios "
                                + "y notificaciones."
                        )
                        .contact(new Contact()
                                .name("Equipo de desarrollo PETSALUD")
                        )
                )

                .components(new Components()
                        .addSecuritySchemes(
                                "basicAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("basic")
                        )
                )

                .addSecurityItem(
                        new SecurityRequirement()
                                .addList("basicAuth")
                );
    }
}