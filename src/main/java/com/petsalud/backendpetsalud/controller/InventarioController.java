package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.service.InventarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.*;

@RestController
@RequestMapping("/api/admin/inventario")
@Tag(name = "Inventario",
     description = "Control de existencias y pedidos por sucursal")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(
            InventarioService inventarioService) {

        this.inventarioService = inventarioService;
    }

    public record InventarioRequest(
            Long productoId,
            Sucursal sucursal,
            Integer stock,
            Integer stockMinimo,
            Integer cantidadReposicion,
            String proveedor
    ) {}

    @PostMapping
    @Operation(summary = "Registrar inventario por sucursal")
    public ResponseEntity<EntityModel<InventarioSucursal>>
            registrarInventario(
                    @RequestBody InventarioRequest request) {

        InventarioSucursal inventario =
                inventarioService.registrarInventario(
                        request.productoId(),
                        request.sucursal(),
                        request.stock(),
                        request.stockMinimo(),
                        request.cantidadReposicion(),
                        request.proveedor()
                );

        EntityModel<InventarioSucursal> modelo =
                EntityModel.of(inventario);

        modelo.add(linkTo(methodOn(InventarioController.class)
                .listarInventario()).withRel("inventario"));

        modelo.add(linkTo(methodOn(InventarioController.class)
                .listarPedidos()).withRel("pedidos"));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(modelo);
    }

    @GetMapping
    @Operation(summary = "Consultar inventario general")
    public CollectionModel<InventarioSucursal> listarInventario() {

        return CollectionModel.of(
                inventarioService.listarInventario(),
                linkTo(methodOn(InventarioController.class)
                        .listarInventario()).withSelfRel(),
                linkTo(methodOn(InventarioController.class)
                        .listarStockBajo()).withRel("stock-bajo"),
                linkTo(methodOn(InventarioController.class)
                        .listarPedidos()).withRel("pedidos"));
    }

    @GetMapping("/sucursal/{sucursal}")
    @Operation(summary = "Consultar existencias por sucursal")
    public CollectionModel<InventarioSucursal> listarPorSucursal(
            @PathVariable Sucursal sucursal) {

        return CollectionModel.of(
                inventarioService.listarPorSucursal(sucursal),
                linkTo(methodOn(InventarioController.class)
                        .listarPorSucursal(sucursal)).withSelfRel());
    }

    @GetMapping("/stock-bajo")
    @Operation(summary = "Consultar productos con bajo stock")
    public CollectionModel<InventarioSucursal> listarStockBajo() {

        return CollectionModel.of(
                inventarioService.listarStockBajo(),
                linkTo(methodOn(InventarioController.class)
                        .listarStockBajo()).withSelfRel());
    }

    @GetMapping("/pedidos")
    @Operation(summary = "Consultar pedidos a proveedores")
    public CollectionModel<PedidoProveedor> listarPedidos() {

        return CollectionModel.of(
                inventarioService.listarPedidos(),
                linkTo(methodOn(InventarioController.class)
                        .listarPedidos()).withSelfRel());
    }

    @PutMapping("/pedidos/{id}/recibir")
    @Operation(
        summary = "Confirmar recepcion de pedido",
        description = "Actualiza el stock de la sucursal y del producto"
    )
    public ResponseEntity<EntityModel<PedidoProveedor>>
            recibirPedido(@PathVariable Long id) {

        PedidoProveedor pedido =
                inventarioService.recibirPedido(id);

        EntityModel<PedidoProveedor> modelo =
                EntityModel.of(pedido);

        modelo.add(
                linkTo(methodOn(InventarioController.class)
                        .listarPedidos())
                        .withRel("pedidos"));

        modelo.add(
                linkTo(methodOn(InventarioController.class)
                        .listarInventario())
                        .withRel("inventario"));

        return ResponseEntity.ok(modelo);
    }

    @GetMapping("/pedidos/pendientes")
    @Operation(summary = "Consultar pedidos pendientes de recepcion")
    public CollectionModel<PedidoProveedor>
            listarPedidosPendientes() {

        return CollectionModel.of(
                inventarioService.listarPedidosPendientes(),
                linkTo(methodOn(InventarioController.class)
                        .listarPedidosPendientes())
                        .withSelfRel());
    }
}
