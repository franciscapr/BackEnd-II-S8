package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.assembler.VentaModelAssembler;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import com.petsalud.backendpetsalud.service.UsuarioService;
import com.petsalud.backendpetsalud.service.VentaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.hateoas.MediaTypes;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(VentaController.class)
@Import({SecurityConfig.class, VentaModelAssembler.class})
class VentaHateoasTest {
    @Autowired private MockMvc mvc;
    @MockBean private VentaService ventaService;
    @MockBean private UsuarioService usuarioService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;

    private Venta venta() {
        return Venta.builder().id(3L).total(new BigDecimal("15000"))
                .usuario(Usuario.builder().id(1L).email("ana@petsalud.cl").build())
                .productos(List.of(Producto.builder().id(7L).nombre("Alimento").build())).build();
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void administradorRecibeEnlacesRelacionados() throws Exception {
        when(ventaService.obtenerVentaPorId(3L)).thenReturn(Optional.of(venta()));
        mvc.perform(get("/api/ventas/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(15000))
                .andExpect(jsonPath("$.usuarioId").value(1))
                .andExpect(jsonPath("$.productosIds[0]").value(7))
                .andExpect(jsonPath("$.usuario").doesNotExist())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/ventas/3"))
                .andExpect(jsonPath("$._links.ventas.href").value("http://localhost/api/ventas"))
                .andExpect(jsonPath("$._links.usuario.href").value("http://localhost/api/usuarios/1"))
                .andExpect(jsonPath("$._links.producto.href").value("http://localhost/api/productos/7"));
    }

    @Test @WithMockUser(username = "ana@petsalud.cl", authorities = "CLIENTE")
    void clienteRecibeSoloEnlacesPermitidos() throws Exception {
        when(ventaService.obtenerVentaPorId(3L)).thenReturn(Optional.of(venta()));
        mvc.perform(get("/api/ventas/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links['historial-compras'].href").value("http://localhost/api/ventas/usuario/1"))
                .andExpect(jsonPath("$._links.productos.href").exists())
                .andExpect(jsonPath("$._links.ventas").doesNotExist())
                .andExpect(jsonPath("$._links.usuario").doesNotExist());
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void listadoIncluyeColeccionYEnlaceSelf() throws Exception {
        when(ventaService.listarTodasLasVentas()).thenReturn(List.of(venta()));
        mvc.perform(get("/api/ventas").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.ventas[0].id").value(3))
                .andExpect(jsonPath("$._embedded.ventas[0]._links.self.href").exists())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/ventas"));
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void historialVacioConservaColeccion() throws Exception {
        when(ventaService.listarVentasPorUsuario(99L)).thenReturn(List.of());
        mvc.perform(get("/api/ventas/usuario/99").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.ventas.length()").value(0))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/ventas/usuario/99"));
    }

    @Test @WithMockUser(username = "otro@petsalud.cl", authorities = "CLIENTE")
    void clienteNoPuedeConsultarVentaAjena() throws Exception {
        when(ventaService.obtenerVentaPorId(3L)).thenReturn(Optional.of(venta()));
        mvc.perform(get("/api/ventas/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isForbidden());
    }
}
