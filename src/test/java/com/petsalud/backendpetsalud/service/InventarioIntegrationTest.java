package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InventarioIntegrationTest {

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    private ReposicionService reposicionService;

    @Autowired
    private VentaService ventaService;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private InventarioSucursalRepository inventarioRepository;

    @Autowired
    private PedidoProveedorRepository pedidoRepository;

    @Autowired
    private RecompensaRepository recompensaRepository;

    @Autowired
    private EntityManager entityManager;

    private Producto producto;
    private Usuario cliente;

    @BeforeEach
    void prepararDatos() {

        producto = Producto.builder()
                .nombre("Alimento PetSalud Test")
                .descripcion("Producto de prueba")
                .categoria("Alimentos")
                .precio(new BigDecimal("14990"))
                .stock(30)
                .build();

        producto = productoRepository.saveAndFlush(producto);

        cliente = Usuario.builder()
                .nombre("Ana")
                .apellido("Perez")
                .email("inventario-test@example.org")
                .password("dato-simulado")
                .rol(Rol.CLIENTE)
                .build();

        cliente = usuarioRepository.saveAndFlush(cliente);
    }

    private InventarioSucursal registrar(int stock) {

        return inventarioService.registrarInventario(
                producto.getId(),
                Sucursal.VINA_DEL_MAR,
                stock,
                5,
                15,
                "Royal Canin");
    }

    @Test
    @DisplayName("INV01 - Registrar inventario por sucursal")
    void registrarInventario() {

        InventarioSucursal inventario = registrar(10);

        assertNotNull(inventario.getId());

        assertEquals(10, inventario.getStock());

        assertEquals(
                Sucursal.VINA_DEL_MAR,
                inventario.getSucursal());

        assertFalse(
                pedidoRepository.existsByInventarioIdAndEstado(
                        inventario.getId(),
                        PedidoProveedor.EstadoPedido.PENDIENTE));
    }

    @Test
    @DisplayName("INV02 - Generar pedido por stock bajo")
    void generarPedidoAutomatico() {

        InventarioSucursal inventario = registrar(2);

        List<PedidoProveedor> pedidos =
                pedidoRepository.findByInventarioId(
                        inventario.getId());

        assertEquals(1, pedidos.size());

        assertEquals(15, pedidos.get(0).getCantidad());

        assertEquals(
                PedidoProveedor.EstadoPedido.PENDIENTE,
                pedidos.get(0).getEstado());
    }

    @Test
    @DisplayName("INV03 - Evitar pedidos duplicados")
    void evitarPedidosDuplicados() {

        InventarioSucursal inventario = registrar(2);

        reposicionService.generarPedidoSiCorresponde(
                inventario.getId());

        reposicionService.generarPedidoSiCorresponde(
                inventario.getId());

        assertEquals(1,
                pedidoRepository.findByInventarioId(
                        inventario.getId()).size());
    }

    @Test
    @DisplayName("INV04 - Rechazar stock superior al disponible")
    void rechazarStockExcesivo() {

        assertThrows(
                IllegalArgumentException.class,
                () -> registrar(50));
    }

    @Test
    @DisplayName("INV05 - Evitar inventario duplicado")
    void evitarInventarioDuplicado() {

        registrar(10);

        assertThrows(
                IllegalArgumentException.class,
                () -> registrar(5));
    }

    @Test
    @DisplayName("INV06 - Actualizar stock al recibir pedido")
    void recibirPedido() {

        InventarioSucursal inventario = registrar(2);

        PedidoProveedor pedido =
                pedidoRepository.findByInventarioId(
                        inventario.getId()).get(0);

        inventarioService.recibirPedido(pedido.getId());

        entityManager.flush();
        entityManager.clear();

        InventarioSucursal actualizado =
                inventarioRepository.findById(
                        inventario.getId()).orElseThrow();

        Producto productoActualizado =
                productoRepository.findById(
                        producto.getId()).orElseThrow();

        assertEquals(17, actualizado.getStock());

        assertEquals(45, productoActualizado.getStock());

        assertEquals(
                PedidoProveedor.EstadoPedido.RECIBIDO,
                pedidoRepository.findById(
                        pedido.getId()).orElseThrow().getEstado());
    }

    @Test
    @DisplayName("INV07 - Impedir recepcion duplicada")
    void impedirRecepcionDuplicada() {

        InventarioSucursal inventario = registrar(2);

        PedidoProveedor pedido =
                pedidoRepository.findByInventarioId(
                        inventario.getId()).get(0);

        inventarioService.recibirPedido(pedido.getId());

        entityManager.flush();

        assertThrows(
                IllegalArgumentException.class,
                () -> inventarioService.recibirPedido(
                        pedido.getId()));
    }

    @Test
    @DisplayName("INV08 - Integracion de venta, stock y fidelizacion")
    void ventaIntegradaConInventario() {

        InventarioSucursal inventario = registrar(5);

        Venta venta = ventaService.realizarVenta(
                cliente.getId(),
                List.of(producto.getId()),
                Sucursal.VINA_DEL_MAR);

        entityManager.flush();
        entityManager.clear();

        assertNotNull(venta.getId());

        assertEquals(29,
                productoRepository.findById(
                        producto.getId()).orElseThrow().getStock());

        assertEquals(4,
                inventarioRepository.findById(
                        inventario.getId()).orElseThrow().getStock());

        assertTrue(
                pedidoRepository.existsByInventarioIdAndEstado(
                        inventario.getId(),
                        PedidoProveedor.EstadoPedido.PENDIENTE));

        List<Recompensa> recompensas =
                recompensaRepository.findByUsuarioId(
                        cliente.getId());

        assertEquals(1, recompensas.size());

        assertEquals(14, recompensas.get(0).getPuntos());
    }
}
