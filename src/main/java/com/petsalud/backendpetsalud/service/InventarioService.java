package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InventarioService {

    private final InventarioSucursalRepository inventarioRepository;
    private final PedidoProveedorRepository pedidoRepository;
    private final ReposicionService reposicionService;
    private final EntityManager entityManager;

    public InventarioService(
            InventarioSucursalRepository inventarioRepository,
            PedidoProveedorRepository pedidoRepository,
            ReposicionService reposicionService,
            EntityManager entityManager) {

        this.inventarioRepository = inventarioRepository;
        this.pedidoRepository = pedidoRepository;
        this.reposicionService = reposicionService;
        this.entityManager = entityManager;
    }

    @Transactional
    public InventarioSucursal registrarInventario(
            Long productoId,
            Sucursal sucursal,
            Integer stock,
            Integer stockMinimo,
            Integer cantidadReposicion,
            String proveedor) {

        if (productoId == null || sucursal == null) {
            throw new IllegalArgumentException(
                    "Producto y sucursal obligatorios");
        }

        if (stock == null || stock < 0 ||
                stockMinimo == null || stockMinimo < 0 ||
                cantidadReposicion == null ||
                cantidadReposicion <= 0) {

            throw new IllegalArgumentException(
                    "Cantidades de inventario invalidas");
        }

        if (proveedor == null || proveedor.isBlank()) {
            throw new IllegalArgumentException(
                    "Proveedor obligatorio");
        }

        Producto producto = entityManager.find(
                Producto.class,
                productoId,
                LockModeType.PESSIMISTIC_WRITE);

        if (producto == null) {
            throw new IllegalArgumentException(
                    "Producto no encontrado");
        }

        if (inventarioRepository
                .findByProductoIdAndSucursal(productoId, sucursal)
                .isPresent()) {

            throw new IllegalArgumentException(
                    "Producto ya registrado en la sucursal");
        }

        // Evitar distribuir mas unidades que el stock disponible
        long asignado = inventarioRepository
                .findByProductoId(productoId)
                .stream()
                .mapToLong(InventarioSucursal::getStock)
                .sum();

        if (producto.getStock() == null ||
                asignado + stock > producto.getStock()) {

            throw new IllegalArgumentException(
                    "Stock superior a las existencias disponibles");
        }

        InventarioSucursal inventario =
                InventarioSucursal.builder()
                        .producto(producto)
                        .sucursal(sucursal)
                        .stock(stock)
                        .stockMinimo(stockMinimo)
                        .cantidadReposicion(cantidadReposicion)
                        .proveedor(proveedor.trim())
                        .build();

        InventarioSucursal guardado =
                inventarioRepository.saveAndFlush(inventario);

        // Verificar inmediatamente si requiere reposicion
        reposicionService.generarPedidoSiCorresponde(
                guardado.getId());

        return guardado;
    }

    public List<InventarioSucursal> listarInventario() {
        return inventarioRepository.findAll();
    }

    public List<InventarioSucursal> listarPorSucursal(
            Sucursal sucursal) {

        return inventarioRepository.findBySucursal(sucursal);
    }

    public List<InventarioSucursal> listarStockBajo() {

        return inventarioRepository.buscarStockBajo();
    }

    public List<PedidoProveedor> listarPedidos() {

        return pedidoRepository.findAll();
    }

    // Recepcion de productos enviados por el proveedor
    @Transactional
    public PedidoProveedor recibirPedido(Long pedidoId) {

        PedidoProveedor pedido = pedidoRepository
                .buscarParaActualizar(pedidoId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Pedido no encontrado"));

        if (pedido.getEstado() !=
                PedidoProveedor.EstadoPedido.PENDIENTE) {

            throw new IllegalArgumentException(
                    "El pedido ya fue procesado");
        }

        Producto producto = pedido.getInventario().getProducto();

        entityManager.refresh(
                producto,
                LockModeType.PESSIMISTIC_WRITE);

        InventarioSucursal inventario =
                pedido.getInventario();

        entityManager.refresh(
                inventario,
                LockModeType.PESSIMISTIC_WRITE);

        // Actualizar existencias de la sucursal
        inventario.setStock(
                Math.addExact(inventario.getStock(),
                        pedido.getCantidad()));

        // Actualizar existencias globales
        producto.setStock(
                Math.addExact(producto.getStock(),
                        pedido.getCantidad()));

        pedido.setEstado(
                PedidoProveedor.EstadoPedido.RECIBIDO);

        inventarioRepository.save(inventario);

        return pedidoRepository.save(pedido);
    }

    public List<PedidoProveedor> listarPedidosPendientes() {

        return pedidoRepository.findByEstado(
                PedidoProveedor.EstadoPedido.PENDIENTE);
    }

    // Descontar existencias de una sucursal al realizar una venta
    @Transactional
    public void descontarPorVenta(
            Long productoId, Sucursal sucursal) {

        List<InventarioSucursal> inventarios =
                inventarioRepository.findByProductoId(productoId);

        // Compatibilidad con productos sin inventario distribuido
        if (inventarios.isEmpty() && sucursal == null) {
            return;
        }

        if (sucursal == null) {
            throw new IllegalArgumentException(
                    "Debe indicar la sucursal de la venta");
        }

        InventarioSucursal encontrado = inventarios.stream()
                .filter(i -> i.getSucursal() == sucursal)
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Producto no disponible en la sucursal"));

        InventarioSucursal inventario =
                inventarioRepository
                        .buscarParaActualizar(encontrado.getId())
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Inventario no encontrado"));

        entityManager.refresh(
                inventario,
                LockModeType.PESSIMISTIC_WRITE);

        if (inventario.getStock() <= 0) {
            throw new IllegalArgumentException(
                    "Stock insuficiente en la sucursal");
        }

        inventario.setStock(inventario.getStock() - 1);

        inventarioRepository.saveAndFlush(inventario);

        // Comprobar si corresponde generar una reposicion
        reposicionService.generarPedidoSiCorresponde(
                inventario.getId());
    }
}
