package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.assembler.CitaModelAssembler;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import com.petsalud.backendpetsalud.service.CitaService;
import com.petsalud.backendpetsalud.service.MascotaService;
import com.petsalud.backendpetsalud.service.UsuarioService;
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

@WebMvcTest(CitaController.class)
@Import({SecurityConfig.class, CitaModelAssembler.class})
class CitaHateoasTest {
    @Autowired private MockMvc mvc;
    @MockBean private CitaService citaService;
    @MockBean private MascotaService mascotaService;
    @MockBean private UsuarioService usuarioService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;

    private Cita cita() {
        Usuario propietario = Usuario.builder().id(1L).email("cliente@example.com").build();
        Usuario veterinario = Usuario.builder().id(2L).email("vet@example.com").build();
        return Cita.builder().id(10L).estado("Agendada").motivo("Control")
                .mascota(Mascota.builder().id(3L).propietario(propietario).build())
                .veterinario(veterinario).build();
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void administradorRecibeEnlacesRelacionados() throws Exception {
        when(citaService.obtenerCitaPorId(10L)).thenReturn(Optional.of(cita()));
        mvc.perform(get("/api/citas/10").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/citas/10"))
                .andExpect(jsonPath("$._links.mascota.href").value("http://localhost/api/mascotas/3"))
                .andExpect(jsonPath("$._links.expedientes.href").value("http://localhost/api/expedientes/mascota/3"));
    }

    @Test @WithMockUser(username = "cliente@example.com", authorities = "CLIENTE")
    void clienteNoRecibeEnlaceClinicoNiAdministrativo() throws Exception {
        when(citaService.obtenerCitaPorId(10L)).thenReturn(Optional.of(cita()));
        mvc.perform(get("/api/citas/10").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.mascota.href").exists())
                .andExpect(jsonPath("$._links.expedientes").doesNotExist())
                .andExpect(jsonPath("$._links.citas").doesNotExist());
    }

    @Test @WithMockUser(username = "vet@example.com", authorities = "VETERINARIO")
    void veterinarioAsignadoRecibeEnlaceClinico() throws Exception {
        when(citaService.obtenerCitaPorId(10L)).thenReturn(Optional.of(cita()));
        mvc.perform(get("/api/citas/10").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.expedientes.href").exists())
                .andExpect(jsonPath("$._links.mascota").doesNotExist());
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void listadoGeneralConEnlaces() throws Exception {
        when(citaService.listarTodasLasCitas()).thenReturn(List.of(cita()));
        mvc.perform(get("/api/citas").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.citas[0].id").value(10))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/citas"));
    }

    @Test @WithMockUser(authorities = "CLIENTE")
    void listadoGeneralRechazaCliente() throws Exception {
        mvc.perform(get("/api/citas").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isForbidden());
        verifyNoInteractions(citaService);
    }
}
