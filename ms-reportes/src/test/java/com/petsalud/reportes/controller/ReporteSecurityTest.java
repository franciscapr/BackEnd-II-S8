package com.petsalud.reportes.controller;

import com.petsalud.reportes.client.VentaClient;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ReporteSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private VentaClient ventaClient;

    private static final String URL =
            "/api/reportes/comercial";

    // Clave independiente para pruebas automatizadas
    private static final byte[] KEY = new byte[32];

    static {
        new SecureRandom().nextBytes(KEY);
    }

    @DynamicPropertySource
    static void configurarJwt(DynamicPropertyRegistry registry) {

        registry.add("JWT_SECRET",
                () -> Base64.getEncoder().encodeToString(KEY));
    }

    // Generacion de tokens firmados para pruebas
    private String generarToken(String rol, boolean expirado) {

        SecretKeySpec key =
                new SecretKeySpec(KEY, "HmacSHA256");

        JwtEncoder encoder =
                new NimbusJwtEncoder(
                        new ImmutableSecret<>(key));

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("petsalud")
                .subject("prueba@example.org")
                .issuedAt(expirado
                        ? now.minusSeconds(1800)
                        : now)
                .expiresAt(expirado
                        ? now.minusSeconds(900)
                        : now.plusSeconds(900))
                .claim("roles", List.of(rol))
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    @Test
    @DisplayName("SEG01 - Rechazar solicitud sin autenticacion")
    void sinAutenticacion() throws Exception {

        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ventaClient);
    }

    @Test
    @DisplayName("SEG02 - Rechazar token invalido")
    void tokenInvalido() throws Exception {

        mockMvc.perform(get(URL)
                .header("Authorization", "Bearer invalido"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ventaClient);
    }

    @Test
    @DisplayName("SEG03 - Denegar acceso a cliente")
    void clienteSinPermiso() throws Exception {

        String token = generarToken("CLIENTE", false);

        mockMvc.perform(get(URL)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        verifyNoInteractions(ventaClient);
    }

    @Test
    @DisplayName("SEG04 - Denegar acceso a veterinario")
    void veterinarioSinPermiso() throws Exception {

        String token = generarToken("VETERINARIO", false);

        mockMvc.perform(get(URL)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        verifyNoInteractions(ventaClient);
    }

    @Test
    @DisplayName("SEG05 - Permitir acceso al administrador")
    void administradorAutorizado() throws Exception {

        String token = generarToken("ADMIN", false);

        when(ventaClient.obtenerVentas(token))
                .thenReturn(List.of());

        mockMvc.perform(get(URL)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidadVentas").value(0))
                .andExpect(jsonPath("$.ingresosTotales").value(0));

        verify(ventaClient).obtenerVentas(token);
    }

    @Test
    @DisplayName("SEG06 - Rechazar token expirado")
    void tokenExpirado() throws Exception {

        String token = generarToken("ADMIN", true);

        mockMvc.perform(get(URL)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ventaClient);
    }

    @Test
    @DisplayName("SEG07 - Validar enlaces HATEOAS")
    void comprobarHateoas() throws Exception {

        String token = generarToken("ADMIN", false);

        when(ventaClient.obtenerVentas(token))
                .thenReturn(List.of());

        mockMvc.perform(get(URL)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").exists());
    }
}
