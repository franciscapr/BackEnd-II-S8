package com.petsalud.backendpetsalud.repository;

import com.petsalud.backendpetsalud.entity.InventarioSucursal;
import com.petsalud.backendpetsalud.entity.Sucursal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface InventarioSucursalRepository
        extends JpaRepository<InventarioSucursal, Long> {

    List<InventarioSucursal> findBySucursal(
            Sucursal sucursal);

    List<InventarioSucursal> findByProductoId(
            Long productoId);

    Optional<InventarioSucursal> findByProductoIdAndSucursal(
            Long productoId, Sucursal sucursal);

    @Query("SELECT i FROM InventarioSucursal i " +
           "WHERE i.stock < i.stockMinimo")
    List<InventarioSucursal> buscarStockBajo();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventarioSucursal i " +
           "WHERE i.id = :id")
    Optional<InventarioSucursal> buscarParaActualizar(
            @Param("id") Long id);
}
