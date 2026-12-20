
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;

import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VentaServiceTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private RecompensaService recompensaService;

    @Mock
    private InventarioService inventarioService;

    @InjectMocks
    private VentaServiceImpl ventaService;

    private Usuario usuario;
    private Producto producto1;
    private Producto producto2;
    private Venta venta;

    @BeforeEach
    void preparar() {

        usuario = new Usuario();

        producto1 = new Producto();
        producto1.setNombre("Alimento para perros");
        producto1.setPrecio(new BigDecimal("15000"));
        producto1.setStock(10);

        producto2 = new Producto();
        producto2.setNombre("Collar para mascotas");
        producto2.setPrecio(new BigDecimal("5000"));
        producto2.setStock(5);

        venta = Venta.builder()
                .usuario(usuario)
                .productos(List.of(producto1))
                .total(new BigDecimal("15000"))
                .build();
    }

    // TEST 1: Venta de un producto

    @Test
    void realizarVentaCorrectamente() {

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(productoRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(producto1));

        when(ventaRepository.save(any(Venta.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Venta resultado =
                ventaService.realizarVenta(1L, List.of(1L));

        assertNotNull(resultado);
        assertEquals(usuario, resultado.getUsuario());
        assertEquals(1, resultado.getProductos().size());
        assertEquals(producto1, resultado.getProductos().get(0));
        assertEquals(new BigDecimal("15000"), resultado.getTotal());
        assertEquals(9, producto1.getStock());
        assertNotNull(resultado.getFecha());

        verify(productoRepository).save(producto1);
        verify(ventaRepository).save(resultado);
    }

    // TEST 2: Venta con multiples productos

    @Test
    void realizarVentaConMultiplesProductos() {

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(productoRepository.findAllById(List.of(1L, 2L)))
                .thenReturn(List.of(producto1, producto2));

        when(ventaRepository.save(any(Venta.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Venta resultado =
                ventaService.realizarVenta(1L, List.of(1L, 2L));

        assertNotNull(resultado);
        assertEquals(2, resultado.getProductos().size());
        assertEquals(new BigDecimal("20000"), resultado.getTotal());

        assertEquals(9, producto1.getStock());
        assertEquals(4, producto2.getStock());

        verify(productoRepository).save(producto1);
        verify(productoRepository).save(producto2);
        verify(ventaRepository).save(resultado);
    }

    // TEST 3: Usuario inexistente

    @Test
    void realizarVentaConUsuarioInexistente() {

        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> ventaService.realizarVenta(
                        99L, List.of(1L)));

        assertEquals("Usuario no encontrado",
                excepcion.getMessage());

        verifyNoInteractions(productoRepository);
        verifyNoInteractions(ventaRepository);
    }

    // TEST 4: Productos inexistentes

    @Test
    void realizarVentaConProductosInexistentes() {

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(productoRepository.findAllById(List.of(1L, 99L)))
                .thenReturn(List.of(producto1));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> ventaService.realizarVenta(
                        1L, List.of(1L, 99L)));

        assertEquals("Algunos productos no fueron encontrados",
                excepcion.getMessage());

        assertEquals(10, producto1.getStock());

        verify(productoRepository, never())
                .save(any(Producto.class));

        verifyNoInteractions(ventaRepository);
    }

    // TEST 5: Producto sin stock

    @Test
    void realizarVentaConProductoSinStock() {

        producto1.setStock(0);

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(productoRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(producto1));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> ventaService.realizarVenta(
                        1L, List.of(1L)));

        assertEquals(
                "El producto Alimento para perros no tiene stock disponible",
                excepcion.getMessage());

        assertEquals(0, producto1.getStock());

        verify(productoRepository, never())
                .save(any(Producto.class));

        verifyNoInteractions(ventaRepository);
    }

    // TEST 6: Producto con stock negativo

    @Test
    void realizarVentaConStockNegativo() {

        producto1.setStock(-1);

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(productoRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(producto1));

        assertThrows(
                IllegalArgumentException.class,
                () -> ventaService.realizarVenta(
                        1L, List.of(1L)));

        assertEquals(-1, producto1.getStock());

        verify(productoRepository, never())
                .save(any(Producto.class));

        verifyNoInteractions(ventaRepository);
    }

    // TEST 7: Venta del ultimo producto disponible

    @Test
    void realizarVentaConUltimoProductoDisponible() {

        producto1.setStock(1);

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(productoRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(producto1));

        when(ventaRepository.save(any(Venta.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Venta resultado =
                ventaService.realizarVenta(1L, List.of(1L));

        assertNotNull(resultado);
        assertEquals(0, producto1.getStock());
        assertEquals(new BigDecimal("15000"), resultado.getTotal());

        verify(productoRepository).save(producto1);
        verify(ventaRepository).save(resultado);
    }

    // TEST 8: Obtener venta existente

    @Test
    void obtenerVentaPorIdCorrectamente() {

        when(ventaRepository.findById(1L))
                .thenReturn(Optional.of(venta));

        Optional<Venta> resultado =
                ventaService.obtenerVentaPorId(1L);

        assertTrue(resultado.isPresent());
        assertEquals(venta, resultado.get());

        verify(ventaRepository).findById(1L);
    }

    // TEST 9: Obtener venta inexistente

    @Test
    void obtenerVentaInexistente() {

        when(ventaRepository.findById(99L))
                .thenReturn(Optional.empty());

        Optional<Venta> resultado =
                ventaService.obtenerVentaPorId(99L);

        assertTrue(resultado.isEmpty());

        verify(ventaRepository).findById(99L);
    }

    // TEST 10: Listar ventas por usuario

    @Test
    void listarVentasPorUsuarioCorrectamente() {

        when(ventaRepository.findByUsuarioId(1L))
                .thenReturn(List.of(venta));

        List<Venta> resultado =
                ventaService.listarVentasPorUsuario(1L);

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(venta, resultado.get(0));
        assertEquals(usuario, resultado.get(0).getUsuario());

        verify(ventaRepository).findByUsuarioId(1L);
    }

    // TEST 11: Usuario sin ventas

    @Test
    void listarVentasPorUsuarioSinResultados() {

        when(ventaRepository.findByUsuarioId(1L))
                .thenReturn(List.of());

        List<Venta> resultado =
                ventaService.listarVentasPorUsuario(1L);

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());

        verify(ventaRepository).findByUsuarioId(1L);
    }

    // TEST 12: Listar todas las ventas

    @Test
    void listarTodasLasVentasCorrectamente() {

        when(ventaRepository.findAll())
                .thenReturn(List.of(venta));

        List<Venta> resultado =
                ventaService.listarTodasLasVentas();

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(venta, resultado.get(0));

        verify(ventaRepository).findAll();
    }


// TEST 13: Impedir descuento parcial de stock

@Test
void impedirDescuentoParcialDeStock() {

    producto1.setStock(10);
    producto2.setStock(0);

    when(usuarioRepository.findById(1L))
            .thenReturn(Optional.of(usuario));

    when(productoRepository.findAllById(List.of(1L, 2L)))
            .thenReturn(List.of(producto1, producto2));

    IllegalArgumentException excepcion = assertThrows(
            IllegalArgumentException.class,
            () -> ventaService.realizarVenta(
                    1L, List.of(1L, 2L)));

    assertEquals(
            "El producto Collar para mascotas no tiene stock disponible",
            excepcion.getMessage());

    assertAll(
        () -> assertEquals(
                10, producto1.getStock(),
                "No se debe descontar stock si la venta falla"),

        () -> assertEquals(0, producto2.getStock()),

        () -> verify(productoRepository, never())
                .save(any(Producto.class)),

        () -> verifyNoInteractions(ventaRepository)
    );
}

// TEST 14: Impedir venta sin productos

@Test
void impedirVentaSinProductos() {

    lenient().when(usuarioRepository.findById(1L))
            .thenReturn(Optional.of(usuario));

    lenient().when(productoRepository.findAllById(
            List.<Long>of()))
            .thenReturn(List.of());

    IllegalArgumentException excepcion = assertThrows(
            IllegalArgumentException.class,
            () -> ventaService.realizarVenta(
                    1L, List.of()));

    assertEquals(
            "La venta debe contener al menos un producto",
            excepcion.getMessage());

    verifyNoInteractions(ventaRepository);

    verify(productoRepository, never())
            .save(any(Producto.class));
}

// TEST 15: Impedir venta con precio negativo

@Test
void impedirVentaConPrecioNegativo() {

    producto1.setPrecio(new BigDecimal("-15000"));

    when(usuarioRepository.findById(1L))
            .thenReturn(Optional.of(usuario));

    when(productoRepository.findAllById(List.of(1L)))
            .thenReturn(List.of(producto1));

    IllegalArgumentException excepcion = assertThrows(
            IllegalArgumentException.class,
            () -> ventaService.realizarVenta(
                    1L, List.of(1L)));

    assertEquals(
            "El producto Alimento para perros tiene un precio invalido",
            excepcion.getMessage());

    assertEquals(10, producto1.getStock());

    verify(productoRepository, never())
            .save(any(Producto.class));

    verifyNoInteractions(ventaRepository);
}

// TEST 16: Impedir descuento si un segundo producto
// tiene un precio invalido

@Test
void impedirDescuentoConSegundoProductoInvalido() {

    producto2.setPrecio(new BigDecimal("-5000"));

    when(usuarioRepository.findById(1L))
            .thenReturn(Optional.of(usuario));

    when(productoRepository.findAllById(List.of(1L, 2L)))
            .thenReturn(List.of(producto1, producto2));

    IllegalArgumentException excepcion = assertThrows(
            IllegalArgumentException.class,
            () -> ventaService.realizarVenta(
                    1L, List.of(1L, 2L)));

    assertEquals(
            "El producto Collar para mascotas tiene un precio invalido",
            excepcion.getMessage());

    assertAll(
        () -> assertEquals(10, producto1.getStock()),
        () -> assertEquals(5, producto2.getStock()),

        () -> verify(productoRepository, never())
                .save(any(Producto.class)),

        () -> verifyNoInteractions(ventaRepository)
    );
}


    @Test
    void generarPuntosAutomaticamentePorCompra() {

        producto1.setPrecio(new BigDecimal("14990"));

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(productoRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(producto1));

        when(ventaRepository.save(any(Venta.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ventaService.realizarVenta(1L, List.of(1L));

        verify(recompensaService).agregarRecompensa(
                eq(1L),
                argThat(recompensa ->
                        recompensa.getPuntos() == 14));
    }

    @Test
    void compraInferiorAMilNoGeneraPuntos() {

        producto1.setPrecio(new BigDecimal("990"));

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(productoRepository.findAllById(List.of(1L)))
                .thenReturn(List.of(producto1));

        when(ventaRepository.save(any(Venta.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ventaService.realizarVenta(1L, List.of(1L));

        verifyNoInteractions(recompensaService);
    }
}
