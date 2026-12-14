package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.assembler.NotificacionModelAssembler;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import com.petsalud.backendpetsalud.service.NotificacionService;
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

@WebMvcTest(NotificacionController.class)
@Import({SecurityConfig.class, NotificacionModelAssembler.class})
class NotificacionHateoasTest {
    @Autowired private MockMvc mvc;
    @MockBean private NotificacionService notificacionService;
    @MockBean private UsuarioService usuarioService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;

    private Usuario propietario() {
        return Usuario.builder().id(1L).email("ana@petsalud.cl").build();
    }
    private Notificacion notificacion() {
        return Notificacion.builder().id(3L).mensaje("Recuerda tu cita")
                .tipo("Recordatorio").leida(false).usuario(propietario()).build();
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void administradorRecibeEnlaces() throws Exception {
        when(notificacionService.obtenerNotificacionPorId(3L)).thenReturn(Optional.of(notificacion()));
        mvc.perform(get("/api/notificaciones/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Recuerda tu cita"))
                .andExpect(jsonPath("$.usuarioId").value(1))
                .andExpect(jsonPath("$.usuario").doesNotExist())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/notificaciones/3"))
                .andExpect(jsonPath("$._links.usuario.href").value("http://localhost/api/usuarios/1"));
    }

    @Test @WithMockUser(username = "ana@petsalud.cl", authorities = "CLIENTE")
    void propietarioRecibeEnlacesPermitidos() throws Exception {
        when(notificacionService.obtenerNotificacionPorId(3L)).thenReturn(Optional.of(notificacion()));
        mvc.perform(get("/api/notificaciones/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links['no-leidas'].href").value("http://localhost/api/notificaciones/usuario/1/no-leidas"))
                .andExpect(jsonPath("$._links['marcar-leida'].href").value("http://localhost/api/notificaciones/3/leida"))
                .andExpect(jsonPath("$._links.usuario").doesNotExist());
    }

    @Test @WithMockUser(username = "ana@petsalud.cl", authorities = "CLIENTE")
    void notificacionLeidaNoIncluyeAccionDeLectura() throws Exception {
        Notificacion n = notificacion();
        n.setLeida(true);
        when(notificacionService.obtenerNotificacionPorId(3L)).thenReturn(Optional.of(n));
        mvc.perform(get("/api/notificaciones/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leida").value(true))
                .andExpect(jsonPath("$._links['marcar-leida']").doesNotExist());
    }

    @Test @WithMockUser(username = "ana@petsalud.cl", authorities = "CLIENTE")
    void listadoPropioIncluyeColeccion() throws Exception {
        when(usuarioService.obtenerUsuarioPorId(1L)).thenReturn(Optional.of(propietario()));
        when(notificacionService.listarNotificacionesPorUsuario(1L)).thenReturn(List.of(notificacion()));
        mvc.perform(get("/api/notificaciones/usuario/1").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.notificaciones[0].id").value(3))
                .andExpect(jsonPath("$._embedded.notificaciones[0]._links.self.href").exists())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/notificaciones/usuario/1"));
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void listadoVacioConservaColeccion() throws Exception {
        when(notificacionService.listarNotificacionesNoLeidas(99L)).thenReturn(List.of());
        mvc.perform(get("/api/notificaciones/usuario/99/no-leidas").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.notificaciones.length()").value(0))
                .andExpect(jsonPath("$._links.self.href").exists());
    }

    @Test @WithMockUser(username = "otro@petsalud.cl", authorities = "CLIENTE")
    void impedirConsultaYLecturaAjena() throws Exception {
        when(notificacionService.obtenerNotificacionPorId(3L)).thenReturn(Optional.of(notificacion()));
        mvc.perform(get("/api/notificaciones/3")).andExpect(status().isForbidden());
        mvc.perform(put("/api/notificaciones/3/leida").with(csrf())).andExpect(status().isForbidden());
        verify(notificacionService, never()).marcarComoLeida(anyLong());
    }

    @Test @WithMockUser(username = "otro@petsalud.cl", authorities = "CLIENTE")
    void impedirListadosAjenos() throws Exception {
        when(usuarioService.obtenerUsuarioPorId(1L)).thenReturn(Optional.of(propietario()));
        mvc.perform(get("/api/notificaciones/usuario/1")).andExpect(status().isForbidden());
        mvc.perform(get("/api/notificaciones/usuario/1/no-leidas")).andExpect(status().isForbidden());
        verifyNoInteractions(notificacionService);
    }

    @Test @WithMockUser(username = "ana@petsalud.cl", authorities = "CLIENTE")
    void propietarioPuedeMarcarLeida() throws Exception {
        when(notificacionService.obtenerNotificacionPorId(3L)).thenReturn(Optional.of(notificacion()));
        mvc.perform(put("/api/notificaciones/3/leida").with(csrf())).andExpect(status().isNoContent());
        verify(notificacionService).marcarComoLeida(3L);
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void marcarNotificacionInexistenteDevuelve404() throws Exception {
        when(notificacionService.obtenerNotificacionPorId(99L)).thenReturn(Optional.empty());
        mvc.perform(put("/api/notificaciones/99/leida").with(csrf())).andExpect(status().isNotFound());
        verify(notificacionService, never()).marcarComoLeida(anyLong());
    }

    @Test @WithMockUser(username = "ana@petsalud.cl", authorities = "CLIENTE")
    void clienteNoPuedeEnviarNiEliminar() throws Exception {
        mvc.perform(post("/api/notificaciones/usuario/1").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"mensaje\":\"Prueba\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/notificaciones/3").with(csrf())).andExpect(status().isForbidden());
        verifyNoInteractions(notificacionService);
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void administradorPuedeEnviarYEliminar() throws Exception {
        when(notificacionService.enviarNotificacion(eq(1L), any(Notificacion.class))).thenReturn(notificacion());
        mvc.perform(post("/api/notificaciones/usuario/1").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":999,\"mensaje\":\"Recuerda tu cita\",\"tipo\":\"Recordatorio\",\"leida\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$._links.self.href").exists());
        verify(notificacionService).enviarNotificacion(eq(1L), argThat(n -> n.getId() == null
                && n.getLeida() == null && "Recuerda tu cita".equals(n.getMensaje())));
        mvc.perform(delete("/api/notificaciones/3").with(csrf())).andExpect(status().isNoContent());
        verify(notificacionService).eliminarNotificacion(3L);
    }

    @Test
    void usuarioNoAutenticadoNoPuedeConsultar() throws Exception {
        mvc.perform(get("/api/notificaciones/3")).andExpect(status().isUnauthorized());
        verifyNoInteractions(notificacionService);
    }
}
