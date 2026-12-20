package com.petsalud.backendpetsalud.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class JwtLoginTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    // Creacion de usuario temporal para pruebas
    private void crearUsuario(Rol rol) {

        Usuario usuario = Usuario.builder()
                .email("prueba@example.org")
                .password(passwordEncoder.encode("Test123456"))
                .nombre("Usuario")
                .apellido("Prueba")
                .rol(rol)
                .build();

        usuarioRepository.saveAndFlush(usuario);
    }

    // Obtencion de un JWT real mediante el endpoint de login
    private String obtenerToken(Rol rol) throws Exception {

        crearUsuario(rol);

        String respuesta = mockMvc.perform(
                post("/api/login")
                        .contentType("application/json")
                        .content("""
                            {
                                "email":"prueba@example.org",
                                "password":"Test123456"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").isNotEmpty())
                .andExpect(jsonPath("$.token_type").value("Bearer"))
                .andExpect(jsonPath("$.expires_in").value(900))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return "Bearer " + objectMapper
                .readTree(respuesta)
                .get("access_token")
                .asText();
    }

    @Test
    @DisplayName("JWT01 - Login correcto y acceso al catalogo")
    void loginCorrecto() throws Exception {

        String token = obtenerToken(Rol.CLIENTE);

        mockMvc.perform(get("/api/productos")
                .header("Authorization", token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("JWT02 - Rechazar password incorrecta")
    void passwordIncorrecta() throws Exception {

        crearUsuario(Rol.CLIENTE);

        mockMvc.perform(post("/api/login")
                .contentType("application/json")
                .content("""
                    {
                        "email":"prueba@example.org",
                        "password":"incorrecta"
                    }
                    """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("JWT03 - Rechazar token invalido")
    void tokenInvalido() throws Exception {

        mockMvc.perform(get("/api/productos")
                .header("Authorization", "Bearer tokenInvalido"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("JWT04 - Cliente sin acceso administrativo")
    void clienteNoPuedeListarUsuarios() throws Exception {

        String token = obtenerToken(Rol.CLIENTE);

        mockMvc.perform(get("/api/usuarios")
                .header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("JWT05 - Administrador con acceso autorizado")
    void administradorPuedeListarUsuarios() throws Exception {

        String token = obtenerToken(Rol.ADMIN);

        mockMvc.perform(get("/api/usuarios")
                .header("Authorization", token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("JWT06 - Veterinario sin acceso administrativo")
    void veterinarioNoPuedeListarUsuarios() throws Exception {

        String token = obtenerToken(Rol.VETERINARIO);

        mockMvc.perform(get("/api/usuarios")
                .header("Authorization", token))
                .andExpect(status().isForbidden());
    }
}
