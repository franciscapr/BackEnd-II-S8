
package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;

import com.petsalud.backendpetsalud.service.CitaService;
import com.petsalud.backendpetsalud.service.MascotaService;
import com.petsalud.backendpetsalud.service.UsuarioService;

import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet
        .request.SecurityMockMvcRequestPostProcessors.csrf;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

@WebMvcTest(CitaController.class)
@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.CitaModelAssembler.class})
class CitaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CitaService citaService;

    @MockBean
    private MascotaService mascotaService;

    @MockBean
    private UsuarioService usuarioService;

    @MockBean
    private UsuarioDetailsService usuarioDetailsService;

    private Cita cita;
    private Mascota mascota;
    private Usuario propietario;
    private Usuario veterinario;

    private LocalDateTime fechaHora;

    @BeforeEach
    void preparar() {

        // Preparar propietario

        propietario = Usuario.builder()
                .id(1L)
                .nombre("Ana")
                .email("ana@petsalud.cl")
                .rol(Rol.CLIENTE)
                .build();

        // Preparar veterinario

        veterinario = Usuario.builder()
                .id(2L)
                .nombre("Carlos")
                .email("carlos@petsalud.cl")
                .rol(Rol.VETERINARIO)
                .build();

        // Preparar mascota

        mascota = Mascota.builder()
                .id(1L)
                .nombre("Nala")
                .especie("Canino")
                .propietario(propietario)
                .build();

        // Preparar fecha futura

        fechaHora = LocalDateTime.now()
                .plusDays(1)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);

        // Preparar cita con relaciones completas

        cita = Cita.builder()
                .id(1L)
                .mascota(mascota)
                .veterinario(veterinario)
                .fechaHora(fechaHora)
                .motivo("Control veterinario")
                .estado("Agendada")
                .build();
    }

    // TEST 1: Agendar una cita correctamente

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void agendarCitaCorrectamente() throws Exception {

        // Simular consulta de mascota propia

        when(mascotaService.obtenerMascotaPorId(1L))
                .thenReturn(Optional.of(mascota));

        when(citaService.agendarCita(
                1L, 2L, fechaHora, "Control veterinario"))
                .thenReturn(cita);

        mockMvc.perform(post("/api/citas")
                .with(csrf())
                .param("mascotaId", "1")
                .param("veterinarioId", "2")
                .param("fechaHora", fechaHora.toString())
                .param("motivo", "Control veterinario"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado")
                        .value("Agendada"))
                .andExpect(jsonPath("$.motivo")
                        .value("Control veterinario"));

        verify(mascotaService)
                .obtenerMascotaPorId(1L);

        verify(citaService).agendarCita(
                1L, 2L, fechaHora, "Control veterinario");
    }

    // TEST 2: Agendar cita sin parametro obligatorio

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void agendarCitaSinMascota() throws Exception {

        mockMvc.perform(post("/api/citas")
                .with(csrf())
                .param("veterinarioId", "2")
                .param("fechaHora", fechaHora.toString())
                .param("motivo", "Control veterinario"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(citaService);
        verifyNoInteractions(mascotaService);
    }

    // TEST 3: Obtener cita existente

    @Test
    @WithMockUser(
            username = "admin@petsalud.cl",
            authorities = "ADMIN")
    void obtenerCitaCorrectamente() throws Exception {

        when(citaService.obtenerCitaPorId(1L))
                .thenReturn(Optional.of(cita));

        mockMvc.perform(get("/api/citas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado")
                        .value("Agendada"));

        verify(citaService)
                .obtenerCitaPorId(1L);
    }

    // TEST 4: Obtener cita inexistente

    @Test
    @WithMockUser(
            username = "admin@petsalud.cl",
            authorities = "ADMIN")
    void obtenerCitaInexistente() throws Exception {

        when(citaService.obtenerCitaPorId(99L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/citas/99"))
                .andExpect(status().isNotFound());

        verify(citaService)
                .obtenerCitaPorId(99L);
    }

    // TEST 5: Actualizar estado como veterinario asignado

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void actualizarEstadoCorrectamente() throws Exception {

        // Simular consulta de la cita original

        when(citaService.obtenerCitaPorId(1L))
                .thenReturn(Optional.of(cita));

        // Simular actualizacion del estado

        when(citaService.actualizarEstadoCita(
                1L, "Atendida"))
                .thenAnswer(invocation -> {

                    cita.setEstado(
                            invocation.getArgument(1));

                    return cita;
                });

        mockMvc.perform(put("/api/citas/1/estado")
                .with(csrf())
                .param("estado", "Atendida"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado")
                        .value("Atendida"));

        verify(citaService)
                .obtenerCitaPorId(1L);

        verify(citaService)
                .actualizarEstadoCita(1L, "Atendida");
    }

    // TEST 6: Cancelar una cita

    @Test
    @WithMockUser(
            username = "admin@petsalud.cl",
            authorities = "ADMIN")
    void cancelarCitaCorrectamente() throws Exception {

        when(citaService.obtenerCitaPorId(1L))
                .thenReturn(Optional.of(cita));

        mockMvc.perform(delete("/api/citas/1")
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(citaService)
                .obtenerCitaPorId(1L);

        verify(citaService)
                .cancelarCita(1L);
    }

    // TEST 7: Listar citas por mascota

    @Test
    @WithMockUser(
            username = "admin@petsalud.cl",
            authorities = "ADMIN")
    void listarCitasPorMascotaCorrectamente()
            throws Exception {

        when(citaService.listarCitasPorMascota(1L))
                .thenReturn(List.of(cita));

        mockMvc.perform(get("/api/citas/mascota/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citas.length()").value(1))
                .andExpect(jsonPath("$._embedded.citas[0].estado")
                        .value("Agendada"));

        verify(citaService)
                .listarCitasPorMascota(1L);
    }

    // TEST 8: Listar agenda del propio veterinario

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void listarCitasPorVeterinarioCorrectamente()
            throws Exception {

        // Simular identificacion del veterinario

        when(usuarioService.obtenerUsuarioPorId(2L))
                .thenReturn(Optional.of(veterinario));

        when(citaService.listarCitasPorVeterinario(2L))
                .thenReturn(List.of(cita));

        mockMvc.perform(get("/api/citas/veterinario/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citas.length()").value(1))
                .andExpect(jsonPath("$._embedded.citas[0].motivo")
                        .value("Control veterinario"));

        verify(usuarioService)
                .obtenerUsuarioPorId(2L);

        verify(citaService)
                .listarCitasPorVeterinario(2L);
    }

    // TEST 9: Listar citas entre fechas

    @Test
    @WithMockUser(
            username = "admin@petsalud.cl",
            authorities = "ADMIN")
    void listarCitasEntreFechasCorrectamente()
            throws Exception {

        LocalDateTime inicio = fechaHora.minusDays(1);
        LocalDateTime fin = fechaHora.plusDays(1);

        when(citaService.listarCitasEntreFechas(
                inicio, fin))
                .thenReturn(List.of(cita));

        mockMvc.perform(get("/api/citas/entre-fechas")
                .param("inicio", inicio.toString())
                .param("fin", fin.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citas.length()").value(1));

        verify(citaService)
                .listarCitasEntreFechas(inicio, fin);
    }

    // TEST 10: Acceso sin autenticacion

    @Test
    void rechazarUsuarioNoAutenticado() throws Exception {

        mockMvc.perform(get("/api/citas/1"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(citaService);
        verifyNoInteractions(mascotaService);
        verifyNoInteractions(usuarioService);
    }

    // TEST 11: Impedir cambio de estado por un cliente

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void impedirActualizacionEstadoPorCliente()
            throws Exception {

        mockMvc.perform(put("/api/citas/1/estado")
                .with(csrf())
                .param("estado", "Atendida"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(citaService);
    }
}
