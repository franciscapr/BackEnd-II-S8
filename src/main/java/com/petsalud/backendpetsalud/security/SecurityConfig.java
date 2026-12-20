
package com.petsalud.backendpetsalud.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@Import(JwtConfig.class)
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private UsuarioDetailsService usuarioDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http, JwtAuthenticationConverter converter) throws Exception {

        http
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/login")
                .csrfTokenRepository(
                    CookieCsrfTokenRepository.withHttpOnlyFalse())
            )

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(
                        "/swagger-ui.html",
                        "/swagger-ui/**",
                        "/v3/api-docs",
                        "/v3/api-docs/**",
                        "/v3/api-docs.yaml"
                ).permitAll()

                // Registro publico y login
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/usuarios/registro",
                    "/api/login"
                ).permitAll()

                // Administracion de usuarios
                .requestMatchers(
                    "/api/usuarios",
                    "/api/usuarios/**")
                    .hasAuthority("ADMIN")

                // Endpoints administrativos
                .requestMatchers("/api/admin/**")
                    .hasAuthority("ADMIN")

                // Endpoints veterinarios
                .requestMatchers("/api/veterinario/**")
                    .hasAnyAuthority("VETERINARIO", "ADMIN")

                // Proteccion de expedientes medicos
                .requestMatchers("/api/expedientes/**")
                    .hasAnyAuthority("VETERINARIO", "ADMIN")

                // Actualizacion del estado de citas
                .requestMatchers(
                    HttpMethod.PUT,
                    "/api/citas/*/estado")
                    .hasAnyAuthority("VETERINARIO", "ADMIN")

                // NUEVO: Listado general de ventas
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/ventas")
                    .hasAuthority("ADMIN")

                // NUEVO: Acceso a operaciones comerciales
                .requestMatchers(
                    "/api/ventas",
                    "/api/ventas/**")
                    .hasAnyAuthority("CLIENTE", "ADMIN")

                    // Administracion del catalogo de productos
                .requestMatchers(HttpMethod.POST, "/api/productos")
                    .hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.PUT, "/api/productos/**")
                    .hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.DELETE, "/api/productos/**")
                    .hasAuthority("ADMIN")

                // Otros endpoints requieren autenticacion
                .anyRequest().authenticated()
            )

            .userDetailsService(usuarioDetailsService)

            .sessionManagement(session -> session
                .sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS)
            )

            .httpBasic(withDefaults())
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(converter)
                )
            );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration)
            throws Exception {

        return authenticationConfiguration
                .getAuthenticationManager();
    }
}
