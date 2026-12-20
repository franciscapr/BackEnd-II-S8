package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.InventarioSucursalRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ProductoServiceImpl implements ProductoService {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private InventarioSucursalRepository inventarioRepository;

    private void validarStock(Integer stock, long asignado) {
        if (stock == null || stock < 0) {
            throw new IllegalArgumentException("El stock debe ser cero o positivo");
        }
        if (stock < asignado) {
            throw new IllegalArgumentException("Stock inferior al distribuido entre sucursales");
        }
    }

    @Override
    public Producto agregarProducto(Producto producto) {
        if (producto.getId() != null) {
            throw new IllegalArgumentException("El alta de producto no admite un ID");
        }
        validarStock(producto.getStock(), 0);
        // Verificar si el producto ya existe
        Optional<Producto> productoExistente = productoRepository.findByNombre(producto.getNombre());
        if (productoExistente.isPresent()) {
            throw new IllegalArgumentException("El producto ya existe");
        }
        return productoRepository.save(producto);
    }

    @Override
    public Optional<Producto> obtenerProductoPorId(Long id) {
        return productoRepository.findById(id);
    }

    @Override
    @Transactional
    public Producto actualizarProducto(Long id, Producto productoActualizado) {
        // Usar el mismo bloqueo de producto que las ventas antes de sumar el inventario.
        return productoRepository.findAllById(List.of(id)).stream().findFirst().map(producto -> {
            long asignado = inventarioRepository.findByProductoId(id).stream()
                    .mapToLong(i -> i.getStock()).sum();
            validarStock(productoActualizado.getStock(), asignado);
            producto.setNombre(productoActualizado.getNombre());
            producto.setDescripcion(productoActualizado.getDescripcion());
            producto.setPrecio(productoActualizado.getPrecio());
            producto.setStock(productoActualizado.getStock());
            producto.setCategoria(productoActualizado.getCategoria());
            return productoRepository.save(producto);
        }).orElseThrow(() -> new IllegalArgumentException("Producto no encontrado"));
    }

    @Override
    public void eliminarProducto(Long id) {
        productoRepository.deleteById(id);
    }

    @Override
    public List<Producto> listarProductos() {
        return productoRepository.findAll();
    }

    @Override
    public List<Producto> listarProductosPorCategoria(String categoria) {
        return productoRepository.findByCategoria(categoria);
    }

    @Override
    public List<Producto> listarProductosConStockBajo(Integer cantidad) {
        return productoRepository.findByStockLessThan(cantidad);
    }
}
