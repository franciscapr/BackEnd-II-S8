
package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.service.VentaService;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(VentaController.class)
@Import({SecurityConfig.class, com.petsalud.backendpetsalud.assembler.VentaModelAssembler.class})
class VentaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private VentaService ventaService;

    @MockBean
    private UsuarioService usuarioService;

    @MockBean
    private UsuarioDetailsService usuarioDetailsService;

    private Usuario usuario;
    private Usuario otroUsuario;

    private Venta venta;
    private Venta ventaAjena;

    @BeforeEach
    void preparar() {

        // Primer cliente: Ana

        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNombre("Ana");
        usuario.setEmail("ana@petsalud.cl");
        usuario.setRol(Rol.CLIENTE);

        // Segundo cliente: Pedro

        otroUsuario = new Usuario();
        otroUsuario.setId(2L);
        otroUsuario.setNombre("Pedro");
        otroUsuario.setEmail("pedro@petsalud.cl");
        otroUsuario.setRol(Rol.CLIENTE);

        // Compra perteneciente a Ana

        venta = Venta.builder()
                .id(1L)
                .usuario(usuario)
                .total(new BigDecimal("15000"))
                .build();

        // Compra perteneciente a Pedro

        ventaAjena = Venta.builder()
                .id(2L)
                .usuario(otroUsuario)
                .total(new BigDecimal("25000"))
                .build();

        // Preparar validaciones de identidad

        when(usuarioService.obtenerUsuarioPorId(1L))
                .thenReturn(Optional.of(usuario));

        when(usuarioService.obtenerUsuarioPorId(2L))
                .thenReturn(Optional.of(otroUsuario));
    }

    // TEST 1: Realizar una compra propia

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void realizarVentaCorrectamente() throws Exception {

        when(ventaService.realizarVenta(
                1L, List.of(1L, 2L)))
                .thenReturn(venta);

        mockMvc.perform(post("/api/ventas")
                .with(csrf())
                .param("usuarioId", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[1, 2]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.total").value(15000));

        verify(ventaService).realizarVenta(
                1L, List.of(1L, 2L));
    }

    // TEST 2: Realizar venta sin usuarioId

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void realizarVentaSinUsuario() throws Exception {

        mockMvc.perform(post("/api/ventas")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("[1, 2]"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ventaService);
    }

    // TEST 3: Realizar venta sin cuerpo JSON

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void realizarVentaSinProductos() throws Exception {

        mockMvc.perform(post("/api/ventas")
                .with(csrf())
                .param("usuarioId", "1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(ventaService);
    }

    // TEST 4: Consultar una compra propia

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void obtenerVentaCorrectamente() throws Exception {

        when(ventaService.obtenerVentaPorId(1L))
                .thenReturn(Optional.of(venta));

        mockMvc.perform(get("/api/ventas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.total").value(15000));

        verify(ventaService).obtenerVentaPorId(1L);
    }

    // TEST 5: Consultar venta inexistente

    @Test
    @WithMockUser(authorities = "ADMIN")
    void obtenerVentaInexistente() throws Exception {

        when(ventaService.obtenerVentaPorId(99L))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/ventas/99"))
                .andExpect(status().isNotFound());

        verify(ventaService).obtenerVentaPorId(99L);
    }

    // TEST 6: Listar compras propias

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void listarVentasPorUsuarioCorrectamente()
            throws Exception {

        when(ventaService.listarVentasPorUsuario(1L))
                .thenReturn(List.of(venta));

        mockMvc.perform(get("/api/ventas/usuario/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.ventas.length()").value(1))
                .andExpect(jsonPath("$._embedded.ventas[0].total").value(15000));

        verify(ventaService).listarVentasPorUsuario(1L);
    }

    // TEST 7: Usuario sin compras

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void listarVentasSinResultados() throws Exception {

        when(ventaService.listarVentasPorUsuario(1L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/ventas/usuario/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.ventas.length()").value(0));

        verify(ventaService).listarVentasPorUsuario(1L);
    }

    // TEST 8: Listar todas las ventas como administrador

    @Test
    @WithMockUser(authorities = "ADMIN")
    void listarTodasLasVentasCorrectamente()
            throws Exception {

        when(ventaService.listarTodasLasVentas())
                .thenReturn(List.of(venta, ventaAjena));

        mockMvc.perform(get("/api/ventas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.ventas.length()").value(2))
                .andExpect(jsonPath("$._embedded.ventas[0].total").value(15000))
                .andExpect(jsonPath("$._embedded.ventas[1].total").value(25000));

        verify(ventaService).listarTodasLasVentas();
    }

    // TEST 9: Acceso sin autenticacion

    @Test
    void rechazarUsuarioNoAutenticado() throws Exception {

        mockMvc.perform(get("/api/ventas/1"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ventaService);
    }

    // TEST 10: Impedir listado general por cliente

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void impedirListadoGeneralPorCliente()
            throws Exception {

        mockMvc.perform(get("/api/ventas"))
                .andExpect(status().isForbidden());

        verify(ventaService, never())
                .listarTodasLasVentas();
    }

    // TEST 11: Impedir consulta de una compra ajena

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void impedirConsultaVentaAjena()
            throws Exception {

        when(ventaService.obtenerVentaPorId(2L))
                .thenReturn(Optional.of(ventaAjena));

        mockMvc.perform(get("/api/ventas/2"))
                .andExpect(status().isForbidden());
    }

    // TEST 12: Impedir listado de compras ajenas

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void impedirListadoVentasDeOtroUsuario()
            throws Exception {

        when(ventaService.listarVentasPorUsuario(2L))
                .thenReturn(List.of(ventaAjena));

        mockMvc.perform(get("/api/ventas/usuario/2"))
                .andExpect(status().isForbidden());

        verify(ventaService, never())
                .listarVentasPorUsuario(2L);
    }

    // TEST 13: Impedir compra a nombre de otro usuario

    @Test
    @WithMockUser(
            username = "ana@petsalud.cl",
            authorities = "CLIENTE")
    void impedirVentaParaOtroUsuario()
            throws Exception {

        mockMvc.perform(post("/api/ventas")
                .with(csrf())
                .param("usuarioId", "2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("[1, 2]"))
                .andExpect(status().isForbidden());

        verify(ventaService, never())
                .realizarVenta(eq(2L), anyList());
    }
}
