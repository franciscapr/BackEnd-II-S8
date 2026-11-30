
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;

import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class VentaServiceImpl implements VentaService {

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Override
    @Transactional
    public Venta realizarVenta(
            Long usuarioId, List<Long> productosIds) {

        // ETAPA 1: Validar que la venta contenga productos

        if (productosIds == null || productosIds.isEmpty()) {

            throw new IllegalArgumentException(
                    "La venta debe contener al menos un producto");
        }

        // ETAPA 2: Verificar la existencia del usuario

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Usuario no encontrado"));

        // ETAPA 3: Verificar la existencia de los productos

        List<Producto> productos =
                productoRepository.findAllById(productosIds);

        if (productos.size() != productosIds.size()) {

            throw new IllegalArgumentException(
                    "Algunos productos no fueron encontrados");
        }

        // ETAPA 4: Validar todos los productos
        // sin modificar el inventario

        BigDecimal total = BigDecimal.ZERO;

        for (Producto producto : productos) {

            // Validar disponibilidad de stock

            if (producto.getStock() <= 0) {

                throw new IllegalArgumentException(
                        "El producto " + producto.getNombre()
                        + " no tiene stock disponible");
            }

            // Validar que el precio exista y no sea negativo

            if (producto.getPrecio() == null
                    || producto.getPrecio()
                            .compareTo(BigDecimal.ZERO) < 0) {

                throw new IllegalArgumentException(
                        "El producto " + producto.getNombre()
                        + " tiene un precio invalido");
            }

            // Calcular el total de la venta

            total = total.add(producto.getPrecio());
        }

        // ETAPA 5: Descontar stock solamente cuando
        // todos los productos sean validos

        for (Producto producto : productos) {

            producto.setStock(producto.getStock() - 1);

            productoRepository.save(producto);
        }

        // ETAPA 6: Construir la venta

        Venta venta = Venta.builder()
                .usuario(usuario)
                .productos(productos)
                .total(total)
                .fecha(LocalDateTime.now())
                .build();

        // ETAPA 7: Guardar la venta

        return ventaRepository.save(venta);
    }

    @Override
    public Optional<Venta> obtenerVentaPorId(Long id) {

        return ventaRepository.findById(id);
    }

    @Override
    public List<Venta> listarVentasPorUsuario(Long usuarioId) {

        return ventaRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public List<Venta> listarTodasLasVentas() {

        return ventaRepository.findAll();
    }
}
