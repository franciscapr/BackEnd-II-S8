package com.petsalud.backendpetsalud.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenAPIConfig {

    @Bean
    public OpenAPI petsaludOpenAPI() {

        return new OpenAPI()

                .info(new Info()
                        .title("API REST PETSALUD")
                        .version("2.0.0")
                        .description(
                                "Sistema backend de la Clinica Veterinaria PETSALUD. "
                                + "Gestion de usuarios, mascotas, citas, "
                                + "expedientes medicos, productos, ventas, "
                                + "recompensas y notificaciones. "
                                + "Autenticacion mediante JWT y autorizacion por roles."
                        )
                        .contact(new Contact()
                                .name("Equipo de desarrollo PETSALUD")
                        )
                )

                .components(new Components()

                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        )

                        .addSecuritySchemes("basicAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("basic")
                        )
                )

                .addSecurityItem(
                        new SecurityRequirement()
                                .addList("bearerAuth")
                )

                .addSecurityItem(
                        new SecurityRequirement()
                                .addList("basicAuth")
                );
    }
}
