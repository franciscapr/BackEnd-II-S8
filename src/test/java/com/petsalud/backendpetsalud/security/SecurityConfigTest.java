
package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;

import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import com.petsalud.backendpetsalud.service.CitaService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet
        .request.SecurityMockMvcRequestPostProcessors.httpBasic;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.status;

@WebMvcTest(ExpedienteMedicoController.class)
@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.ExpedienteMedicoModelAssembler.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private UsuarioDetailsService usuarioDetailsService;

    @MockBean
    private ExpedienteMedicoService expedienteMedicoService;

    @MockBean
    private CitaService citaService;

    private Usuario veterinario;
    private Mascota mascota;
    private Cita cita;

    @BeforeEach
    void preparar() {

        // Generar password cifrada mediante BCrypt

        String password =
                passwordEncoder.encode("123456");

        // Simular usuario CLIENTE

        when(usuarioDetailsService.loadUserByUsername(
                "cliente@petsalud.cl"))
                .thenReturn(
                        User.withUsername("cliente@petsalud.cl")
                                .password(password)
                                .authorities("CLIENTE")
                                .build());

        // Simular usuario VETERINARIO

        when(usuarioDetailsService.loadUserByUsername(
                "veterinario@petsalud.cl"))
                .thenReturn(
                        User.withUsername("veterinario@petsalud.cl")
                                .password(password)
                                .authorities("VETERINARIO")
                                .build());

        // Simular usuario ADMIN

        when(usuarioDetailsService.loadUserByUsername(
                "admin@petsalud.cl"))
                .thenReturn(
                        User.withUsername("admin@petsalud.cl")
                                .password(password)
                                .authorities("ADMIN")
                                .build());

        // Preparar entidad veterinario

        veterinario = Usuario.builder()
                .id(2L)
                .nombre("Carlos")
                .email("veterinario@petsalud.cl")
                .rol(Rol.VETERINARIO)
                .build();

        // Preparar mascota

        mascota = Mascota.builder()
                .id(1L)
                .nombre("Nala")
                .especie("Canino")
                .build();

        // Preparar cita asignada al veterinario

        cita = Cita.builder()
                .id(1L)
                .mascota(mascota)
                .veterinario(veterinario)
                .fechaHora(
                        LocalDateTime.now().plusDays(1))
                .motivo("Control veterinario")
                .estado("Agendada")
                .build();

        // Simular asignacion del paciente

        when(citaService.listarCitasPorMascota(1L))
                .thenReturn(List.of(cita));

        // Simular listado de expedientes

        when(expedienteMedicoService
                .listarRegistrosPorMascota(1L))
                .thenReturn(List.of());
    }

    // TEST 1: Usuario sin autenticacion

    @Test
    void rechazarUsuarioNoAutenticado() throws Exception {

        mockMvc.perform(
                get("/api/expedientes/mascota/1"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(expedienteMedicoService);
        verifyNoInteractions(citaService);
    }

    // TEST 2: Credenciales incorrectas

    @Test
    void rechazarPasswordIncorrecta() throws Exception {

        mockMvc.perform(
                get("/api/expedientes/mascota/1")
                .with(httpBasic(
                        "cliente@petsalud.cl",
                        "incorrecta")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(expedienteMedicoService);
        verifyNoInteractions(citaService);
    }

    // TEST 3: Acceso permitido al veterinario asignado

    @Test
    void permitirAccesoVeterinario() throws Exception {

        mockMvc.perform(
                get("/api/expedientes/mascota/1")
                .with(httpBasic(
                        "veterinario@petsalud.cl",
                        "123456")))
                .andExpect(status().isOk());

        // Comprobar que se verifica la asignacion

        verify(citaService)
                .listarCitasPorMascota(1L);

        // Comprobar que se consultan los expedientes

        verify(expedienteMedicoService)
                .listarRegistrosPorMascota(1L);
    }

    // TEST 4: Acceso permitido al administrador

    @Test
    void permitirAccesoAdministrador() throws Exception {

        mockMvc.perform(
                get("/api/expedientes/mascota/1")
                .with(httpBasic(
                        "admin@petsalud.cl",
                        "123456")))
                .andExpect(status().isOk());

        verify(expedienteMedicoService)
                .listarRegistrosPorMascota(1L);

        // El administrador no necesita una cita asignada

        verifyNoInteractions(citaService);
    }

    // TEST 5: Acceso prohibido al cliente

    @Test
    void rechazarAccesoCliente() throws Exception {

        mockMvc.perform(
                get("/api/expedientes/mascota/1")
                .with(httpBasic(
                        "cliente@petsalud.cl",
                        "123456")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(expedienteMedicoService);
        verifyNoInteractions(citaService);
    }
}
