
package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Rol;

import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import com.petsalud.backendpetsalud.service.CitaService;

import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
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

@WebMvcTest(ExpedienteMedicoController.class)
@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.ExpedienteMedicoModelAssembler.class})
class ExpedienteMedicoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExpedienteMedicoService expedienteMedicoService;

    @MockBean
    private CitaService citaService;

    @MockBean
    private UsuarioDetailsService usuarioDetailsService;

    private ExpedienteMedico registro;
    private ExpedienteMedico registroAjeno;

    private Mascota mascota;
    private Mascota mascotaAjena;

    private Usuario veterinario;
    private Usuario otroVeterinario;

    private Cita cita;
    private Cita citaAjena;

    private static final String REGISTRO_JSON = """
            {
                "descripcion": "Control veterinario",
                "diagnostico": "Paciente saludable",
                "tratamiento": "No requiere tratamiento"
            }
            """;

    @BeforeEach
    void preparar() {

        // Preparar veterinario autenticado

        veterinario = Usuario.builder()
                .id(2L)
                .nombre("Carlos")
                .email("carlos@petsalud.cl")
                .rol(Rol.VETERINARIO)
                .build();

        // Preparar otro veterinario

        otroVeterinario = Usuario.builder()
                .id(3L)
                .nombre("Maria")
                .email("maria@petsalud.cl")
                .rol(Rol.VETERINARIO)
                .build();

        // Preparar mascotas

        mascota = Mascota.builder()
                .id(1L)
                .nombre("Nala")
                .especie("Canino")
                .build();

        mascotaAjena = Mascota.builder()
                .id(2L)
                .nombre("Max")
                .especie("Canino")
                .build();

        // Preparar cita asignada a Carlos

        cita = Cita.builder()
                .id(1L)
                .mascota(mascota)
                .veterinario(veterinario)
                .fechaHora(LocalDateTime.now().plusDays(1))
                .motivo("Control veterinario")
                .estado("Agendada")
                .build();

        // Preparar cita asignada a Maria

        citaAjena = Cita.builder()
                .id(2L)
                .mascota(mascotaAjena)
                .veterinario(otroVeterinario)
                .fechaHora(LocalDateTime.now().plusDays(1))
                .motivo("Control veterinario")
                .estado("Agendada")
                .build();

        // Preparar expediente del paciente asignado

        registro = ExpedienteMedico.builder()
                .id(1L)
                .mascota(mascota)
                .veterinario(veterinario)
                .fecha(LocalDateTime.now())
                .descripcion("Control veterinario")
                .diagnostico("Paciente saludable")
                .tratamiento("No requiere tratamiento")
                .build();

        // Preparar expediente de otro paciente

        registroAjeno = ExpedienteMedico.builder()
                .id(2L)
                .mascota(mascotaAjena)
                .veterinario(otroVeterinario)
                .fecha(LocalDateTime.now())
                .descripcion("Control veterinario")
                .diagnostico("Paciente saludable")
                .tratamiento("No requiere tratamiento")
                .build();

        // Simular asignaciones veterinarias

        when(citaService.listarCitasPorMascota(1L))
                .thenReturn(List.of(cita));

        when(citaService.listarCitasPorMascota(2L))
                .thenReturn(List.of(citaAjena));
    }

    // TEST 1: Agregar registro como veterinario autorizado

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void agregarRegistroCorrectamente() throws Exception {

        when(expedienteMedicoService.agregarRegistro(
                eq(1L), eq(2L),
                any(ExpedienteMedico.class)))
                .thenReturn(registro);

        mockMvc.perform(post("/api/expedientes")
                .with(csrf())
                .param("mascotaId", "1")
                .param("veterinarioId", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(REGISTRO_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.diagnostico")
                        .value("Paciente saludable"));

        verify(expedienteMedicoService).agregarRegistro(
                eq(1L), eq(2L),
                any(ExpedienteMedico.class));
    }

    // TEST 2: Agregar registro sin mascota

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void agregarRegistroSinMascota() throws Exception {

        mockMvc.perform(post("/api/expedientes")
                .with(csrf())
                .param("veterinarioId", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(REGISTRO_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(expedienteMedicoService);
    }

    // TEST 3: Agregar registro sin cuerpo JSON

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void agregarRegistroSinBody() throws Exception {

        mockMvc.perform(post("/api/expedientes")
                .with(csrf())
                .param("mascotaId", "1")
                .param("veterinarioId", "2")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(expedienteMedicoService);
    }

    // TEST 4: Obtener registro de paciente asignado

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void obtenerRegistroCorrectamente() throws Exception {

        when(expedienteMedicoService.obtenerRegistroPorId(1L))
                .thenReturn(Optional.of(registro));

        mockMvc.perform(get("/api/expedientes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(expedienteMedicoService)
                .obtenerRegistroPorId(1L);
    }

    // TEST 5: Obtener registro inexistente

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void obtenerRegistroInexistente() throws Exception {

        when(expedienteMedicoService.obtenerRegistroPorId(99L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/expedientes/99"))
                .andExpect(status().isNotFound());

        verify(expedienteMedicoService)
                .obtenerRegistroPorId(99L);
    }

    // TEST 6: Listar registros de paciente asignado

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void listarRegistrosPorMascota() throws Exception {

        when(expedienteMedicoService
                .listarRegistrosPorMascota(1L))
                .thenReturn(List.of(registro));

        mockMvc.perform(get("/api/expedientes/mascota/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.expedientes.length()").value(1))
                .andExpect(jsonPath("$._embedded.expedientes[0].id").value(1));

        verify(expedienteMedicoService)
                .listarRegistrosPorMascota(1L);
    }

    // TEST 7: Mascota sin registros medicos

    @Test
    @WithMockUser(
            username = "admin@petsalud.cl",
            authorities = "ADMIN")
    void listarRegistrosSinResultados() throws Exception {

        when(expedienteMedicoService
                .listarRegistrosPorMascota(99L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/expedientes/mascota/99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.expedientes.length()").value(0));

        verify(expedienteMedicoService)
                .listarRegistrosPorMascota(99L);
    }

    // TEST 8: Eliminar registro como administrador

    @Test
    @WithMockUser(
            username = "admin@petsalud.cl",
            authorities = "ADMIN")
    void eliminarRegistroCorrectamente() throws Exception {

        mockMvc.perform(delete("/api/expedientes/1")
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(expedienteMedicoService)
                .eliminarRegistro(1L);
    }

    // TEST 9: Acceso sin autenticacion

    @Test
    void rechazarUsuarioNoAutenticado() throws Exception {

        mockMvc.perform(get("/api/expedientes/1"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(expedienteMedicoService);
    }

    // TEST 10: Impedir consulta por cliente

    @Test
    @WithMockUser(
            username = "cliente@petsalud.cl",
            authorities = "CLIENTE")
    void impedirConsultaPorCliente() throws Exception {

        mockMvc.perform(get("/api/expedientes/1"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(expedienteMedicoService);
    }

    // TEST 11: Impedir creacion por cliente

    @Test
    @WithMockUser(
            username = "cliente@petsalud.cl",
            authorities = "CLIENTE")
    void impedirCreacionPorCliente() throws Exception {

        mockMvc.perform(post("/api/expedientes")
                .with(csrf())
                .param("mascotaId", "1")
                .param("veterinarioId", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(REGISTRO_JSON))
                .andExpect(status().isForbidden());

        verifyNoInteractions(expedienteMedicoService);
    }

    // TEST 12: Impedir eliminacion por cliente

    @Test
    @WithMockUser(
            username = "cliente@petsalud.cl",
            authorities = "CLIENTE")
    void impedirEliminacionPorCliente() throws Exception {

        mockMvc.perform(delete("/api/expedientes/1")
                .with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(expedienteMedicoService);
    }

    // TEST 13: Impedir registro a nombre de otro veterinario

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void impedirRegistroANombreDeOtroVeterinario()
            throws Exception {

        mockMvc.perform(post("/api/expedientes")
                .with(csrf())
                .param("mascotaId", "1")
                .param("veterinarioId", "3")
                .contentType(MediaType.APPLICATION_JSON)
                .content(REGISTRO_JSON))
                .andExpect(status().isForbidden());

        verify(expedienteMedicoService, never())
                .agregarRegistro(
                        anyLong(),
                        anyLong(),
                        any(ExpedienteMedico.class));
    }

    // TEST 14: Impedir registro para paciente no asignado

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void impedirRegistroParaPacienteNoAsignado()
            throws Exception {

        mockMvc.perform(post("/api/expedientes")
                .with(csrf())
                .param("mascotaId", "2")
                .param("veterinarioId", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(REGISTRO_JSON))
                .andExpect(status().isForbidden());

        verify(expedienteMedicoService, never())
                .agregarRegistro(
                        anyLong(),
                        anyLong(),
                        any(ExpedienteMedico.class));
    }

    // TEST 15: Impedir consulta de expediente no autorizado

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void impedirConsultaDeExpedienteNoAsignado()
            throws Exception {

        when(expedienteMedicoService.obtenerRegistroPorId(2L))
                .thenReturn(Optional.of(registroAjeno));

        mockMvc.perform(get("/api/expedientes/2"))
                .andExpect(status().isForbidden());
    }

    // TEST 16: Impedir listado de expedientes no autorizados

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void impedirListadoDePacienteNoAsignado()
            throws Exception {

        mockMvc.perform(get("/api/expedientes/mascota/2"))
                .andExpect(status().isForbidden());

        verify(expedienteMedicoService, never())
                .listarRegistrosPorMascota(2L);
    }

    // TEST 17: Impedir eliminacion por veterinario

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void impedirEliminacionPorVeterinario()
            throws Exception {

        mockMvc.perform(delete("/api/expedientes/1")
                .with(csrf()))
                .andExpect(status().isForbidden());

        verify(expedienteMedicoService, never())
                .eliminarRegistro(1L);
    }

    // TEST 18: Impedir acceso basado en cita cancelada

    @Test
    @WithMockUser(
            username = "carlos@petsalud.cl",
            authorities = "VETERINARIO")
    void impedirAccesoConCitaCancelada()
            throws Exception {

        cita.setEstado("Cancelada");

        mockMvc.perform(get("/api/expedientes/mascota/1"))
                .andExpect(status().isForbidden());

        verify(expedienteMedicoService, never())
                .listarRegistrosPorMascota(1L);
    }

    // TEST 19: Permitir registro por administrador

    @Test
    @WithMockUser(
            username = "admin@petsalud.cl",
            authorities = "ADMIN")
    void permitirRegistroPorAdministrador()
            throws Exception {

        when(expedienteMedicoService.agregarRegistro(
                eq(2L), eq(3L),
                any(ExpedienteMedico.class)))
                .thenReturn(registroAjeno);

        mockMvc.perform(post("/api/expedientes")
                .with(csrf())
                .param("mascotaId", "2")
                .param("veterinarioId", "3")
                .contentType(MediaType.APPLICATION_JSON)
                .content(REGISTRO_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));

        verify(expedienteMedicoService).agregarRegistro(
                eq(2L), eq(3L),
                any(ExpedienteMedico.class));
    }
}
