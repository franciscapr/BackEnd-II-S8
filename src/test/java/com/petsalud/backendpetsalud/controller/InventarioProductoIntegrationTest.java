package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;
import com.petsalud.backendpetsalud.service.InventarioService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(authorities = "ADMIN")
class InventarioProductoIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private PedidoProveedorRepository pedidoRepository;

    private Producto producto;

    private static final String INVENTARIO =
            "/api/admin/inventario";

    private static final String PRODUCTOS =
            "/api/productos";

    @BeforeEach
    void preparar() {

        producto = Producto.builder()
                .nombre("Alimento Integracion")
                .descripcion("Producto de prueba")
                .categoria("Alimentos")
                .precio(new BigDecimal("14990"))
                .stock(30)
                .build();

        producto = productoRepository.saveAndFlush(producto);
    }

    private InventarioSucursal crearInventario() {

        return inventarioService.registrarInventario(
                producto.getId(),
                Sucursal.VINA_DEL_MAR,
                2,
                5,
                15,
                "Royal Canin");
    }

    @Test
    @DisplayName("API01 - Registrar inventario")
    void registrarInventario() throws Exception {

        String json = """
                {
                    "productoId": %d,
                    "sucursal": "VINA_DEL_MAR",
                    "stock": 10,
                    "stockMinimo": 5,
                    "cantidadReposicion": 15,
                    "proveedor": "Royal Canin"
                }
                """.formatted(producto.getId());

        mvc.perform(post(INVENTARIO)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stock").value(10))
                .andExpect(jsonPath("$._links.inventario").exists());
    }

    @Test
    @DisplayName("API02 - Listar inventario general")
    void listarInventario() throws Exception {

        crearInventario();

        mvc.perform(get(INVENTARIO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self").exists());
    }

    @Test
    @DisplayName("API03 - Consultar inventario por sucursal")
    void listarPorSucursal() throws Exception {

        crearInventario();

        mvc.perform(get(INVENTARIO + "/sucursal/VINA_DEL_MAR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").exists());
    }

    @Test
    @DisplayName("API04 - Detectar stock bajo")
    void consultarStockBajo() throws Exception {

        crearInventario();

        mvc.perform(get(INVENTARIO + "/stock-bajo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").exists());
    }

    @Test
    @DisplayName("API05 - Consultar pedidos de proveedores")
    void listarPedidos() throws Exception {

        crearInventario();

        mvc.perform(get(INVENTARIO + "/pedidos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").exists());
    }

    @Test
    @DisplayName("API06 - Consultar pedidos pendientes")
    void pedidosPendientes() throws Exception {

        crearInventario();

        mvc.perform(get(INVENTARIO + "/pedidos/pendientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").exists());
    }

    @Test
    @DisplayName("API07 - Confirmar recepcion de pedido")
    void recibirPedido() throws Exception {

        InventarioSucursal inventario = crearInventario();

        PedidoProveedor pedido =
                pedidoRepository.findByInventarioId(
                        inventario.getId()).get(0);

        mvc.perform(put(INVENTARIO + "/pedidos/"
                        + pedido.getId() + "/recibir")
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECIBIDO"))
                .andExpect(jsonPath("$.inventario.stock").value(17));
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    @DisplayName("API08 - Denegar inventario a clientes")
    void clienteSinPermiso() throws Exception {

        mvc.perform(get(INVENTARIO))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("API09 - Registrar producto")
    void registrarProducto() throws Exception {

        mvc.perform(post(PRODUCTOS)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "nombre":"Collar Integracion",
                        "descripcion":"Collar para perros",
                        "precio":5990,
                        "stock":20,
                        "categoria":"Accesorios"
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre")
                        .value("Collar Integracion"));
    }

    @Test
    @DisplayName("API10 - Consultar producto por ID")
    void consultarProducto() throws Exception {

        mvc.perform(get(PRODUCTOS + "/" + producto.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(30))
                .andExpect(jsonPath("$._links.self").exists());
    }

    @Test
    @DisplayName("API11 - Actualizar producto")
    void actualizarProducto() throws Exception {

        mvc.perform(put(PRODUCTOS + "/" + producto.getId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "nombre":"Alimento actualizado",
                        "descripcion":"Producto actualizado",
                        "precio":16990,
                        "stock":35,
                        "categoria":"Alimentos"
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(35));
    }

    @Test
    @DisplayName("API12 - Eliminar producto")
    void eliminarProducto() throws Exception {

        mvc.perform(delete(PRODUCTOS + "/" + producto.getId())
                .with(csrf()))
                .andExpect(status().isNoContent());

        mvc.perform(get(PRODUCTOS + "/" + producto.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("API13 - Listar productos")
    void listarProductos() throws Exception {

        mvc.perform(get(PRODUCTOS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").exists());
    }

    @Test
    @DisplayName("API14 - Filtrar productos por categoria")
    void listarPorCategoria() throws Exception {

        mvc.perform(get(PRODUCTOS + "/categoria")
                .param("categoria", "Alimentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").exists());
    }

    @Test
    @DisplayName("API15 - Consultar productos con stock bajo")
    void productosStockBajo() throws Exception {

        mvc.perform(get(PRODUCTOS + "/stock-bajo")
                .param("cantidad", "40"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").exists());
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    @DisplayName("API16 - Impedir modificar productos como cliente")
    void clienteNoPuedeModificarProductos() throws Exception {

        mvc.perform(put(PRODUCTOS + "/" + producto.getId())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rechazarStockInferiorALaSumaDeDosSucursales() throws Exception {
        crearInventario();
        inventarioService.registrarInventario(producto.getId(), Sucursal.SANTIAGO,
                8, 5, 15, "Proveedor de prueba");

        mvc.perform(put(PRODUCTOS + "/" + producto.getId()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nombre":"Prueba","precio":14990,"stock":9}
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Stock inferior al distribuido entre sucursales"));
        org.junit.jupiter.api.Assertions.assertEquals(30, producto.getStock());
    }

    @Test
    void aceptarStockIgualAlDistribuido() throws Exception {
        crearInventario();
        mvc.perform(put(PRODUCTOS + "/" + producto.getId()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nombre":"Prueba","precio":14990,"stock":2}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(2));
    }

    @Test
    void rechazarAltaConStockNegativo() throws Exception {
        mvc.perform(post(PRODUCTOS).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nombre":"Prueba","precio":14990,"stock":-1}
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El stock debe ser cero o positivo"));
    }

    @Test
    void rechazarSegundaRecepcionSinDuplicarExistencias() throws Exception {
        InventarioSucursal inventario = crearInventario();
        Long pedidoId = pedidoRepository.findByInventarioId(inventario.getId()).get(0).getId();
        String ruta = INVENTARIO + "/pedidos/" + pedidoId + "/recibir";
        mvc.perform(put(ruta).with(csrf())).andExpect(status().isOk());
        mvc.perform(put(ruta).with(csrf())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El pedido ya fue procesado"));
        org.junit.jupiter.api.Assertions.assertEquals(45, producto.getStock());
        org.junit.jupiter.api.Assertions.assertEquals(17, inventario.getStock());
    }
}
