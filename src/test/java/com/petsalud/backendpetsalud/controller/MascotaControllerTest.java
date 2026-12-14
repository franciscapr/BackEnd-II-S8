
package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;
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
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MascotaController.class)
@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.MascotaModelAssembler.class})
class MascotaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MascotaService mascotaService;

    @MockBean
    private UsuarioService usuarioService;

    @MockBean
    private UsuarioDetailsService usuarioDetailsService;

    private Mascota mascota;
    private Mascota mascotaAjena;

    private Usuario propietario;
    private Usuario otroPropietario;

    @BeforeEach
    void preparar() {

        // Primer propietario: Ana

        propietario = new Usuario();
        propietario.setId(1L);
        propietario.setNombre("Ana");
        propietario.setEmail("ana@petsalud.cl");
        propietario.setRol(Rol.CLIENTE);

        // Segundo propietario: Pedro

        otroPropietario = new Usuario();
        otroPropietario.setId(2L);
        otroPropietario.setNombre("Pedro");
        otroPropietario.setEmail("pedro@petsalud.cl");
        otroPropietario.setRol(Rol.CLIENTE);

        // Mascota perteneciente a Ana

        mascota = new Mascota();
        mascota.setId(1L);
        mascota.setNombre("Luna");
        mascota.setEspecie("Gato");
        mascota.setPropietario(propietario);

        // Mascota perteneciente a Pedro

        mascotaAjena = new Mascota();
        mascotaAjena.setId(2L);
        mascotaAjena.setNombre("Max");
        mascotaAjena.setEspecie("Perro");
        mascotaAjena.setPropietario(otroPropietario);

        // Datos para futuras validaciones de propiedad

        when(usuarioService.obtenerUsuarioPorId(1L))
                .thenReturn(Optional.of(propietario));

        when(usuarioService.obtenerUsuarioPorId(2L))
                .thenReturn(Optional.of(otroPropietario));
    }

    // TEST 1: Registrar mascota propia

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void registrarMascotaCorrectamente() throws Exception {

        when(mascotaService.registrarMascota(
                any(Mascota.class), eq(1L)))
                .thenReturn(mascota);

        mockMvc.perform(post("/api/mascotas/propietario/1")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "nombre": "Luna",
                        "especie": "Gato"
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Luna"))
                .andExpect(jsonPath("$.especie").value("Gato"));

        verify(mascotaService).registrarMascota(
                argThat(m -> "Luna".equals(m.getNombre())),
                eq(1L));
    }

    // TEST 2: Registrar mascota sin cuerpo JSON

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void registrarMascotaSinBody() throws Exception {

        mockMvc.perform(post("/api/mascotas/propietario/1")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(mascotaService);
    }

    // TEST 3: Obtener mascota existente

    @Test
    @WithMockUser(authorities = "ADMIN")
    void obtenerMascotaCorrectamente() throws Exception {

        when(mascotaService.obtenerMascotaPorId(1L))
                .thenReturn(Optional.of(mascota));

        mockMvc.perform(get("/api/mascotas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nombre").value("Luna"));

        verify(mascotaService).obtenerMascotaPorId(1L);
    }

    // TEST 4: Obtener mascota inexistente

    @Test
    @WithMockUser(authorities = "ADMIN")
    void obtenerMascotaInexistente() throws Exception {

        when(mascotaService.obtenerMascotaPorId(99L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/mascotas/99"))
                .andExpect(status().isNotFound());

        verify(mascotaService).obtenerMascotaPorId(99L);
    }

    // TEST 5: Actualizar mascota propia

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void actualizarMascotaCorrectamente() throws Exception {

        mascota.setNombre("Luna actualizada");

        when(mascotaService.obtenerMascotaPorId(1L))
                .thenReturn(Optional.of(mascota));

        when(mascotaService.actualizarMascota(
                eq(1L), any(Mascota.class)))
                .thenReturn(mascota);

        mockMvc.perform(put("/api/mascotas/1")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "nombre": "Luna actualizada",
                        "especie": "Gato"
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre")
                        .value("Luna actualizada"));

        verify(mascotaService).actualizarMascota(
                eq(1L), any(Mascota.class));
    }

    // TEST 6: Eliminar mascota propia

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void eliminarMascotaCorrectamente() throws Exception {

        when(mascotaService.obtenerMascotaPorId(1L))
                .thenReturn(Optional.of(mascota));

        mockMvc.perform(delete("/api/mascotas/1")
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(mascotaService).eliminarMascota(1L);
    }

    // TEST 7: Listar mascotas propias

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void listarMascotasPorPropietario() throws Exception {

        when(mascotaService.listarMascotasPorPropietario(1L))
                .thenReturn(List.of(mascota));

        mockMvc.perform(get("/api/mascotas/propietario/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.mascotas.length()").value(1))
                .andExpect(jsonPath("$._embedded.mascotas[0].nombre").value("Luna"));

        verify(mascotaService)
                .listarMascotasPorPropietario(1L);
    }

    // TEST 8: Listado de mascotas vacio

    @Test
    @WithMockUser(authorities = "ADMIN")
    void listarMascotasSinResultados() throws Exception {

        when(mascotaService.listarMascotasPorPropietario(99L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/mascotas/propietario/99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.mascotas.length()").value(0));

        verify(mascotaService)
                .listarMascotasPorPropietario(99L);
    }

    // TEST 9: Acceso sin autenticacion

    @Test
    void rechazarUsuarioNoAutenticado() throws Exception {

        mockMvc.perform(get("/api/mascotas/1"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(mascotaService);
    }

    // TEST 10: Impedir consulta de mascota ajena

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void impedirConsultaMascotaAjena() throws Exception {

        when(mascotaService.obtenerMascotaPorId(2L))
                .thenReturn(Optional.of(mascotaAjena));

        mockMvc.perform(get("/api/mascotas/2"))
                .andExpect(status().isForbidden());
    }

    // TEST 11: Impedir actualizacion de mascota ajena

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void impedirActualizacionMascotaAjena()
            throws Exception {

        when(mascotaService.obtenerMascotaPorId(2L))
                .thenReturn(Optional.of(mascotaAjena));

        mockMvc.perform(put("/api/mascotas/2")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "nombre": "Nombre modificado"
                    }
                    """))
                .andExpect(status().isForbidden());

        verify(mascotaService, never())
                .actualizarMascota(eq(2L), any(Mascota.class));
    }

    // TEST 12: Impedir eliminacion de mascota ajena

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void impedirEliminacionMascotaAjena()
            throws Exception {

        when(mascotaService.obtenerMascotaPorId(2L))
                .thenReturn(Optional.of(mascotaAjena));

        mockMvc.perform(delete("/api/mascotas/2")
                .with(csrf()))
                .andExpect(status().isForbidden());

        verify(mascotaService, never())
                .eliminarMascota(2L);
    }

    // TEST 13: Impedir registro a nombre de otro propietario

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void impedirRegistroParaOtroPropietario()
            throws Exception {

        mockMvc.perform(post("/api/mascotas/propietario/2")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "nombre": "Nueva mascota",
                        "especie": "Perro"
                    }
                    """))
                .andExpect(status().isForbidden());

        verify(mascotaService, never())
                .registrarMascota(any(Mascota.class), eq(2L));
    }

    // TEST 14: Impedir listado de mascotas ajenas

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void impedirListadoMascotasDeOtroPropietario()
            throws Exception {

        when(mascotaService.listarMascotasPorPropietario(2L))
                .thenReturn(List.of(mascotaAjena));

        mockMvc.perform(get("/api/mascotas/propietario/2"))
                .andExpect(status().isForbidden());

        verify(mascotaService, never())
                .listarMascotasPorPropietario(2L);
    }
}
