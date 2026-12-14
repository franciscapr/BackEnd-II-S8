package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.assembler.RecompensaModelAssembler;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import com.petsalud.backendpetsalud.service.RecompensaService;
import com.petsalud.backendpetsalud.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RecompensaController.class)
@Import({SecurityConfig.class, RecompensaModelAssembler.class})
class RecompensaHateoasTest {
    @Autowired private MockMvc mvc;
    @MockBean private RecompensaService recompensaService;
    @MockBean private UsuarioService usuarioService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;

    private Usuario propietario() {
        return Usuario.builder().id(1L).email("ana@petsalud.cl").build();
    }
    private Recompensa recompensa() {
        return Recompensa.builder().id(3L).puntos(100)
                .descripcion("Puntos por compra").usuario(propietario()).build();
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void administradorRecibeEnlaces() throws Exception {
        when(recompensaService.obtenerRecompensaPorId(3L)).thenReturn(Optional.of(recompensa()));
        mvc.perform(get("/api/recompensas/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.puntos").value(100))
                .andExpect(jsonPath("$.usuarioId").value(1))
                .andExpect(jsonPath("$.usuario").doesNotExist())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/recompensas/3"))
                .andExpect(jsonPath("$._links.usuario.href").value("http://localhost/api/usuarios/1"));
    }

    @Test @WithMockUser(username = "ana@petsalud.cl", authorities = "CLIENTE")
    void propietarioRecibeEnlacesPermitidos() throws Exception {
        when(recompensaService.obtenerRecompensaPorId(3L)).thenReturn(Optional.of(recompensa()));
        mvc.perform(get("/api/recompensas/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links['recompensas-usuario'].href").value("http://localhost/api/recompensas/usuario/1"))
                .andExpect(jsonPath("$._links.usuario").doesNotExist());
    }

    @Test @WithMockUser(username = "ana@petsalud.cl", authorities = "CLIENTE")
    void listadoPropioIncluyeColeccion() throws Exception {
        when(usuarioService.obtenerUsuarioPorId(1L)).thenReturn(Optional.of(propietario()));
        when(recompensaService.listarRecompensasPorUsuario(1L)).thenReturn(List.of(recompensa()));
        mvc.perform(get("/api/recompensas/usuario/1").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.recompensas[0].id").value(3))
                .andExpect(jsonPath("$._embedded.recompensas[0]._links.self.href").exists())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/recompensas/usuario/1"));
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void listadoVacioConservaColeccion() throws Exception {
        when(recompensaService.listarRecompensasPorUsuario(99L)).thenReturn(List.of());
        mvc.perform(get("/api/recompensas/usuario/99").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.recompensas.length()").value(0))
                .andExpect(jsonPath("$._links.self.href").exists());
    }

    @Test @WithMockUser(username = "otro@petsalud.cl", authorities = "CLIENTE")
    void impedirConsultaDeRecompensaAjena() throws Exception {
        when(recompensaService.obtenerRecompensaPorId(3L)).thenReturn(Optional.of(recompensa()));
        mvc.perform(get("/api/recompensas/3")).andExpect(status().isForbidden());
    }

    @Test @WithMockUser(username = "otro@petsalud.cl", authorities = "CLIENTE")
    void impedirListadoAjeno() throws Exception {
        when(usuarioService.obtenerUsuarioPorId(1L)).thenReturn(Optional.of(propietario()));
        mvc.perform(get("/api/recompensas/usuario/1")).andExpect(status().isForbidden());
        verifyNoInteractions(recompensaService);
    }

    @Test @WithMockUser(username = "ana@petsalud.cl", authorities = "CLIENTE")
    void clienteNoPuedeAsignarNiEliminarPuntos() throws Exception {
        mvc.perform(post("/api/recompensas/usuario/1").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"puntos\":100}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/recompensas/3").with(csrf())).andExpect(status().isForbidden());
        verifyNoInteractions(recompensaService);
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void administradorPuedeAsignarYEliminarPuntos() throws Exception {
        when(recompensaService.agregarRecompensa(eq(1L), any(Recompensa.class))).thenReturn(recompensa());
        mvc.perform(post("/api/recompensas/usuario/1").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":999,\"puntos\":100,\"descripcion\":\"Puntos por compra\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").exists());
        verify(recompensaService).agregarRecompensa(eq(1L), argThat(r -> r.getId() == null && Integer.valueOf(100).equals(r.getPuntos())));
        mvc.perform(delete("/api/recompensas/3").with(csrf())).andExpect(status().isNoContent());
        verify(recompensaService).eliminarRecompensa(3L);
    }

    @Test
    void usuarioNoAutenticadoNoPuedeConsultar() throws Exception {
        mvc.perform(get("/api/recompensas/3")).andExpect(status().isUnauthorized());
        verifyNoInteractions(recompensaService);
    }
}
