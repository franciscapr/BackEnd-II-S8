package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.assembler.UsuarioModelAssembler;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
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

@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, UsuarioModelAssembler.class})
class UsuarioHateoasTest {
    @Autowired private MockMvc mvc;
    @MockBean private UsuarioService usuarioService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;

    private Usuario usuario() {
        return Usuario.builder().id(1L).nombre("Ana").apellido("Pérez")
                .email("ana@petsalud.cl").password("hash-de-prueba")
                .rol(Rol.CLIENTE).build();
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void administradorRecibeEnlacesSinPassword() throws Exception {
        when(usuarioService.obtenerUsuarioPorId(1L)).thenReturn(Optional.of(usuario()));
        mvc.perform(get("/api/usuarios/1").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.mascotas").doesNotExist())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/usuarios/1"))
                .andExpect(jsonPath("$._links.usuarios.href").value("http://localhost/api/usuarios"))
                .andExpect(jsonPath("$._links.mascotas.href").value("http://localhost/api/mascotas/propietario/1"))
                .andExpect(jsonPath("$._links['historial-compras'].href").value("http://localhost/api/ventas/usuario/1"))
                .andExpect(jsonPath("$._links.recompensas.href").value("http://localhost/api/recompensas/usuario/1"));
    }

    @Test
    void registroPublicoNoOfreceEnlacesAdministrativos() throws Exception {
        when(usuarioService.registrarUsuario(any(Usuario.class))).thenReturn(usuario());
        mvc.perform(post("/api/usuarios/registro").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).accept(MediaTypes.HAL_JSON)
                        .content("""
                                {"nombre":"Ana","email":"ana@petsalud.cl","password":"ClaveDemo123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$._links.self").doesNotExist())
                .andExpect(jsonPath("$._links.usuarios").doesNotExist())
                .andExpect(jsonPath("$._links.mascotas.href").exists())
                .andExpect(jsonPath("$._links.productos.href").exists());
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void listadoIncluyeColeccionYEnlaceSelf() throws Exception {
        when(usuarioService.listarUsuarios()).thenReturn(List.of(usuario()));
        mvc.perform(get("/api/usuarios").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.usuarios[0].id").value(1))
                .andExpect(jsonPath("$._embedded.usuarios[0].password").doesNotExist())
                .andExpect(jsonPath("$._embedded.usuarios[0]._links.self.href").exists())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/usuarios"));
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void listadoVacioConservaColeccion() throws Exception {
        when(usuarioService.listarUsuarios()).thenReturn(List.of());
        mvc.perform(get("/api/usuarios").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.usuarios.length()").value(0))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/usuarios"));
    }

    @Test @WithMockUser(authorities = "CLIENTE")
    void clienteNoPuedeConsultarEndpointAdministrativo() throws Exception {
        mvc.perform(get("/api/usuarios/1").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isForbidden());
        verifyNoInteractions(usuarioService);
    }
}
