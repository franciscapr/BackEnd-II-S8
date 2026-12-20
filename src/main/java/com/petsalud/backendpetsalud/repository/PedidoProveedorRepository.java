package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.PedidoProveedor;
import com.petsalud.backendpetsalud.entity.PedidoProveedor.EstadoPedido;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoProveedorRepository
        extends JpaRepository<PedidoProveedor, Long> {

    @org.springframework.data.jpa.repository.Lock(
        jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query(
        "SELECT p FROM PedidoProveedor p WHERE p.id = :id")
    java.util.Optional<PedidoProveedor> buscarParaActualizar(
        @org.springframework.data.repository.query.Param("id") Long id);


    List<PedidoProveedor> findByEstado(
            EstadoPedido estado);

    List<PedidoProveedor> findByInventarioId(
            Long inventarioId);

    boolean existsByInventarioIdAndEstado(
            Long inventarioId,
            EstadoPedido estado);
}
