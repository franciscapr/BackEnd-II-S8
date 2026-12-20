package com.petsalud.backendpetsalud.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "inventario_sucursal",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"producto_id", "sucursal"}
    )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventarioSucursal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Sucursal sucursal;

    @Column(nullable = false)
    private Integer stock;

    @Column(nullable = false)
    private Integer stockMinimo;

    @Column(nullable = false)
    private Integer cantidadReposicion;

    @Column(nullable = false)
    private String proveedor;

    @Version
    private Long version;
}
