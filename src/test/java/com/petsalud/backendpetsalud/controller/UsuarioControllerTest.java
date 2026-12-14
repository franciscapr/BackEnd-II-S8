
package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.service.UsuarioService;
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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.UsuarioModelAssembler.class})
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UsuarioService usuarioService;

    @MockBean
    private UsuarioDetailsService usuarioDetailsService;

    private Usuario usuario;

    @BeforeEach
    void preparar() {

        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNombre("Ana");
        usuario.setApellido("Perez");
        usuario.setEmail("ana@petsalud.cl");
        usuario.setPassword(
                new BCryptPasswordEncoder().encode("123456"));
        usuario.setRol(Rol.CLIENTE);
    }

    // TEST 1: Registro sin exponer password

    @Test
    void registrarUsuarioSinExponerPassword() throws Exception {

        when(usuarioService.registrarUsuario(any(Usuario.class)))
                .thenReturn(usuario);

        mockMvc.perform(post("/api/usuarios/registro")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "nombre": "Ana",
                        "apellido": "Perez",
                        "email": "ana@petsalud.cl",
                        "password": "123456"
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.email")
                        .value("ana@petsalud.cl"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(usuarioService).registrarUsuario(
                argThat(u -> "123456".equals(u.getPassword())));
    }

    // TEST 2: Usuario sin autenticacion

    @Test
    void rechazarUsuarioNoAutenticado() throws Exception {

        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(usuarioService);
    }

    // TEST 3: Impedir que un cliente liste usuarios

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void rechazarListadoDeUsuariosPorCliente() throws Exception {

        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(usuarioService);
    }

    // TEST 4: Administrador puede listar usuarios

    @Test
    @WithMockUser(authorities = "ADMIN")
    void permitirListadoDeUsuariosPorAdmin() throws Exception {

        when(usuarioService.listarUsuarios())
                .thenReturn(List.of(usuario));

        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.usuarios[0].nombre").value("Ana"))
                .andExpect(jsonPath("$._embedded.usuarios[0].email")
                        .value("ana@petsalud.cl"));

        verify(usuarioService).listarUsuarios();
    }

    // TEST 5: Obtener usuario existente

    @Test
    @WithMockUser(authorities = "ADMIN")
    void obtenerUsuarioCorrectamente() throws Exception {

        when(usuarioService.obtenerUsuarioPorId(1L))
                .thenReturn(Optional.of(usuario));

        mockMvc.perform(get("/api/usuarios/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Ana"));

        verify(usuarioService).obtenerUsuarioPorId(1L);
    }

    // TEST 6: Obtener usuario inexistente

    @Test
    @WithMockUser(authorities = "ADMIN")
    void obtenerUsuarioInexistente() throws Exception {

        when(usuarioService.obtenerUsuarioPorId(99L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/usuarios/99"))
                .andExpect(status().isNotFound());

        verify(usuarioService).obtenerUsuarioPorId(99L);
    }

    // TEST 7: Actualizar usuario

    @Test
    @WithMockUser(authorities = "ADMIN")
    void actualizarUsuarioCorrectamente() throws Exception {

        usuario.setNombre("Maria");

        when(usuarioService.actualizarUsuario(
                eq(1L), any(Usuario.class)))
                .thenReturn(usuario);

        mockMvc.perform(put("/api/usuarios/1")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "nombre": "Maria",
                        "apellido": "Perez"
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Maria"));

        verify(usuarioService).actualizarUsuario(
                eq(1L), any(Usuario.class));
    }

    // TEST 8: Eliminar usuario

    @Test
    @WithMockUser(authorities = "ADMIN")
    void eliminarUsuarioCorrectamente() throws Exception {

        mockMvc.perform(delete("/api/usuarios/1")
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(usuarioService).eliminarUsuario(1L);
    }
}
