package com.petsalud.reportes.controller;

import com.petsalud.reportes.client.VentaClient;
import com.petsalud.reportes.client.CitaClient;
import com.petsalud.reportes.dto.VentaDto;
import java.math.BigDecimal;
import java.time.LocalDateTime;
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

    @MockBean
    private CitaClient citaClient;

    private static final String TENDENCIAS = "/api/reportes/tendencias";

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

    @Test
    void agrupaPorMesOrdenaServiciosYExcluyeCanceladas() throws Exception {
        String token = generarToken("ADMIN", false);
        LocalDateTime enero = LocalDateTime.of(2026, 1, 12, 10, 0);
        when(ventaClient.obtenerVentas(token)).thenReturn(List.of(
                new VentaDto(1L, enero, BigDecimal.TEN, 1L, List.of(1L)),
                new VentaDto(2L, enero.minusMonths(1), BigDecimal.ONE, 1L, List.of(1L)),
                new VentaDto(3L, enero, BigDecimal.TEN, 1L, List.of(1L))));
        when(citaClient.listar(token)).thenReturn(List.of(
                new CitaClient.Cita("Agendada", "Vacunación anual"),
                new CitaClient.Cita("Atendida", "VACUNA"),
                new CitaClient.Cita("Cancelada", "Vacuna"),
                new CitaClient.Cita("Confirmada", "Control")));
        mockMvc.perform(get(TENDENCIAS).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comprasMensuales[0].periodo").value("2025-12"))
                .andExpect(jsonPath("$.comprasMensuales[1].compras").value(2))
                .andExpect(jsonPath("$.comprasMensuales[1].ingresos").value(20))
                .andExpect(jsonPath("$.serviciosMasSolicitados[0].servicio").value("Vacunación"))
                .andExpect(jsonPath("$.serviciosMasSolicitados[0].solicitudes").value(2))
                .andExpect(jsonPath("$._links.comercial.href").exists());
    }

    @Test
    void tendenciasSinDatos() throws Exception {
        String token = generarToken("ADMIN", false);
        when(ventaClient.obtenerVentas(token)).thenReturn(List.of());
        when(citaClient.listar(token)).thenReturn(List.of());
        mockMvc.perform(get(TENDENCIAS).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comprasMensuales").isEmpty())
                .andExpect(jsonPath("$.serviciosMasSolicitados").isEmpty());
    }

    @Test
    void tendenciasRequierenLogin() throws Exception {
        mockMvc.perform(get(TENDENCIAS)).andExpect(status().isUnauthorized());
        verifyNoInteractions(ventaClient, citaClient);
    }

    @Test
    void clienteSinAccesoATendencias() throws Exception {
        mockMvc.perform(get(TENDENCIAS).header("Authorization",
                        "Bearer " + generarToken("CLIENTE", false)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(ventaClient, citaClient);
    }
}
