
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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet
        .request.SecurityMockMvcRequestPostProcessors.*;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

@WebMvcTest(CitaController.class)
@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.CitaModelAssembler.class})
class CitaAutorizacionTest {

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

    private Usuario ana;
    private Usuario pedro;
    private Usuario veterinario1;
    private Usuario veterinario2;

    private Mascota mascotaPropia;
    private Mascota mascotaAjena;

    private Cita citaPropia;
    private Cita citaAjena;

    private LocalDateTime fecha;

    @BeforeEach
    void preparar() {

        ana = Usuario.builder()
                .id(1L)
                .nombre("Ana")
                .email("ana@petsalud.cl")
                .rol(Rol.CLIENTE)
                .build();

        pedro = Usuario.builder()
                .id(2L)
                .nombre("Pedro")
                .email("pedro@petsalud.cl")
                .rol(Rol.CLIENTE)
                .build();

        veterinario1 = Usuario.builder()
                .id(3L)
                .nombre("Carlos")
                .email("carlos@petsalud.cl")
                .rol(Rol.VETERINARIO)
                .build();

        veterinario2 = Usuario.builder()
                .id(4L)
                .nombre("Maria")
                .email("maria@petsalud.cl")
                .rol(Rol.VETERINARIO)
                .build();

        mascotaPropia = Mascota.builder()
                .id(1L)
                .nombre("Luna")
                .propietario(ana)
                .build();

        mascotaAjena = Mascota.builder()
                .id(2L)
                .nombre("Max")
                .propietario(pedro)
                .build();

        fecha = LocalDateTime.now()
                .plusDays(1)
                .withNano(0);

        citaPropia = Cita.builder()
                .id(1L)
                .mascota(mascotaPropia)
                .veterinario(veterinario1)
                .fechaHora(fecha)
                .motivo("Control veterinario")
                .estado("Agendada")
                .build();

        citaAjena = Cita.builder()
                .id(2L)
                .mascota(mascotaAjena)
                .veterinario(veterinario2)
                .fechaHora(fecha)
                .motivo("Vacunacion")
                .estado("Agendada")
                .build();

        when(mascotaService.obtenerMascotaPorId(1L))
                .thenReturn(Optional.of(mascotaPropia));

        when(mascotaService.obtenerMascotaPorId(2L))
                .thenReturn(Optional.of(mascotaAjena));

        when(citaService.obtenerCitaPorId(1L))
                .thenReturn(Optional.of(citaPropia));

        when(citaService.obtenerCitaPorId(2L))
                .thenReturn(Optional.of(citaAjena));

        when(usuarioService.obtenerUsuarioPorId(3L))
                .thenReturn(Optional.of(veterinario1));

        when(usuarioService.obtenerUsuarioPorId(4L))
                .thenReturn(Optional.of(veterinario2));
    }

    // TEST 1: Cliente no puede consultar una cita ajena

    @Test
    void impedirConsultaDeCitaAjena() throws Exception {

        mockMvc.perform(get("/api/citas/2")
                .with(user("ana@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "CLIENTE"))))
                .andExpect(status().isForbidden());
    }

    // TEST 2: Cliente no puede cancelar una cita ajena

    @Test
    void impedirCancelacionDeCitaAjena() throws Exception {

        mockMvc.perform(delete("/api/citas/2")
                .with(user("ana@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "CLIENTE")))
                .with(csrf()))
                .andExpect(status().isForbidden());

        verify(citaService, never())
                .cancelarCita(2L);
    }

    // TEST 3: Cliente no puede agendar para mascota ajena

    @Test
    void impedirAgendamientoParaMascotaAjena()
            throws Exception {

        mockMvc.perform(post("/api/citas")
                .param("mascotaId", "2")
                .param("veterinarioId", "3")
                .param("fechaHora", fecha.toString())
                .param("motivo", "Control veterinario")
                .with(user("ana@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "CLIENTE")))
                .with(csrf()))
                .andExpect(status().isForbidden());

        verify(citaService, never())
                .agendarCita(
                        anyLong(),
                        anyLong(),
                        any(LocalDateTime.class),
                        anyString());
    }

    // TEST 4: Cliente no puede listar citas de mascota ajena

    @Test
    void impedirListadoDeCitasDeMascotaAjena()
            throws Exception {

        mockMvc.perform(get("/api/citas/mascota/2")
                .with(user("ana@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "CLIENTE"))))
                .andExpect(status().isForbidden());

        verify(citaService, never())
                .listarCitasPorMascota(2L);
    }

    // TEST 5: Veterinario no puede consultar cita no asignada

    @Test
    void impedirConsultaDeCitaNoAsignada()
            throws Exception {

        mockMvc.perform(get("/api/citas/2")
                .with(user("carlos@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "VETERINARIO"))))
                .andExpect(status().isForbidden());
    }

    // TEST 6: Veterinario no puede modificar cita no asignada

    @Test
    void impedirActualizacionDeCitaNoAsignada()
            throws Exception {

        mockMvc.perform(put("/api/citas/2/estado")
                .param("estado", "Atendida")
                .with(user("carlos@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "VETERINARIO")))
                .with(csrf()))
                .andExpect(status().isForbidden());

        verify(citaService, never())
                .actualizarEstadoCita(2L, "Atendida");
    }

    // TEST 7: Veterinario no puede consultar agenda ajena

    @Test
    void impedirConsultaDeAgendaAjena()
            throws Exception {

        mockMvc.perform(get("/api/citas/veterinario/4")
                .with(user("carlos@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "VETERINARIO"))))
                .andExpect(status().isForbidden());

        verify(citaService, never())
                .listarCitasPorVeterinario(4L);
    }

    // TEST 8: Cliente no puede consultar listado general

    @Test
    void impedirListadoGeneralDeCitas()
            throws Exception {

        mockMvc.perform(get("/api/citas/entre-fechas")
                .param("inicio", fecha.minusDays(1).toString())
                .param("fin", fecha.plusDays(1).toString())
                .with(user("ana@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "CLIENTE"))))
                .andExpect(status().isForbidden());

        verify(citaService, never())
                .listarCitasEntreFechas(
                        any(LocalDateTime.class),
                        any(LocalDateTime.class));
    }

    // TEST 9: Cliente puede consultar su propia cita

    @Test
    void permitirConsultaDeCitaPropia()
            throws Exception {

        mockMvc.perform(get("/api/citas/1")
                .with(user("ana@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "CLIENTE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    // TEST 10: Veterinario puede consultar su propia agenda

    @Test
    void permitirConsultaDeAgendaPropia()
            throws Exception {

        when(citaService.listarCitasPorVeterinario(3L))
                .thenReturn(List.of(citaPropia));

        mockMvc.perform(get("/api/citas/veterinario/3")
                .with(user("carlos@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "VETERINARIO"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citas[0].id").value(1));
    }

    // TEST 11: Administrador puede consultar cualquier cita

    @Test
    void permitirConsultaDeCitaAlAdministrador()
            throws Exception {

        mockMvc.perform(get("/api/citas/2")
                .with(user("admin@petsalud.cl")
                        .authorities(
                                new SimpleGrantedAuthority(
                                        "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
    }
}
