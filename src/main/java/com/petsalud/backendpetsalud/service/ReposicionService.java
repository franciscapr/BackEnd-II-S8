package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.InventarioSucursal;
import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.entity.PedidoProveedor.EstadoPedido;

import com.petsalud.backendpetsalud.repository.InventarioSucursalRepository;
import com.petsalud.backendpetsalud.repository.PedidoProveedorRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReposicionService {

    private final InventarioSucursalRepository inventarioRepository;
    private final PedidoProveedorRepository pedidoRepository;

    public ReposicionService(
            InventarioSucursalRepository inventarioRepository,
            PedidoProveedorRepository pedidoRepository) {

        this.inventarioRepository = inventarioRepository;
        this.pedidoRepository = pedidoRepository;
    }

    // Revision automatica cada 60 segundos
    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    @Transactional
    public void revisarInventario() {

        List<InventarioSucursal> inventarios =
                inventarioRepository.buscarStockBajo();

        inventarios.stream()
                .map(InventarioSucursal::getId)
                .sorted()
                .forEach(this::generarPedidoSiCorresponde);
    }

    @Transactional
    public void generarPedidoSiCorresponde(Long inventarioId) {

        InventarioSucursal inventario =
                inventarioRepository
                        .buscarParaActualizar(inventarioId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Inventario no encontrado"));

        if (inventario.getStock() >= inventario.getStockMinimo()) {
            return;
        }

        boolean pendiente =
                pedidoRepository.existsByInventarioIdAndEstado(
                        inventarioId,
                        EstadoPedido.PENDIENTE);

        if (pendiente) {
            return;
        }

        if (inventario.getCantidadReposicion() <= 0) {
            throw new IllegalArgumentException(
                    "Cantidad de reposicion invalida");
        }

        PedidoProveedor pedido = PedidoProveedor.builder()
                .inventario(inventario)
                .proveedor(inventario.getProveedor())
                .cantidad(inventario.getCantidadReposicion())
                .fecha(LocalDateTime.now())
                .estado(EstadoPedido.PENDIENTE)
                .build();

        pedidoRepository.save(pedido);
    }
}
