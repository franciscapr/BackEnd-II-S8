package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.assembler.ExpedienteMedicoModelAssembler;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import com.petsalud.backendpetsalud.service.CitaService;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.hateoas.MediaTypes;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ExpedienteMedicoController.class)
@Import({SecurityConfig.class, ExpedienteMedicoModelAssembler.class})
class ExpedienteMedicoHateoasTest {
    @Autowired private MockMvc mvc;
    @MockBean private ExpedienteMedicoService expedienteMedicoService;
    @MockBean private CitaService citaService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;

    private ExpedienteMedico registro() {
        return ExpedienteMedico.builder().id(10L).diagnostico("Paciente sano")
                .mascota(Mascota.builder().id(3L).build())
                .veterinario(Usuario.builder().id(2L).email("vet@example.com").build()).build();
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void administradorRecibeEnlaces() throws Exception {
        when(expedienteMedicoService.obtenerRegistroPorId(10L)).thenReturn(Optional.of(registro()));
        mvc.perform(get("/api/expedientes/10").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/expedientes/10"))
                .andExpect(jsonPath("$._links.mascota.href").value("http://localhost/api/mascotas/3"))
                .andExpect(jsonPath("$._links.historial-clinico.href").value("http://localhost/api/expedientes/mascota/3"))
                .andExpect(jsonPath("$.veterinario").doesNotExist());
    }

    @Test @WithMockUser(username = "vet@example.com", authorities = "VETERINARIO")
    void veterinarioAutorizadoRecibeHistorialSinEnlacesAdministrativos() throws Exception {
        ExpedienteMedico registro = registro();
        when(expedienteMedicoService.obtenerRegistroPorId(10L)).thenReturn(Optional.of(registro));
        when(citaService.listarCitasPorMascota(3L)).thenReturn(List.of(Cita.builder()
                .estado("Agendada").mascota(registro.getMascota()).veterinario(registro.getVeterinario()).build()));
        mvc.perform(get("/api/expedientes/10").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.historial-clinico.href").exists())
                .andExpect(jsonPath("$._links.expedientes").doesNotExist())
                .andExpect(jsonPath("$._links.mascota").doesNotExist());
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void listadoGeneralConHal() throws Exception {
        when(expedienteMedicoService.listarTodosLosExpedientes()).thenReturn(List.of(registro()));
        mvc.perform(get("/api/expedientes").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.expedientes[0].id").value(10))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/expedientes"));
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void historialVacioConservaColeccion() throws Exception {
        when(expedienteMedicoService.listarRegistrosPorMascota(3L)).thenReturn(List.of());
        mvc.perform(get("/api/expedientes/mascota/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.expedientes.length()").value(0))
                .andExpect(jsonPath("$._links.self.href").exists());
    }

    @Test @WithMockUser(authorities = "CLIENTE")
    void clienteNoPuedeConsultarExpedientes() throws Exception {
        mvc.perform(get("/api/expedientes/10").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isForbidden());
        verifyNoInteractions(expedienteMedicoService);
    }
}
