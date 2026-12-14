package com.petsalud.backendpetsalud.assembler;

import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.entity.Producto;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class ProductoModelAssembler
        implements RepresentationModelAssembler<Producto, EntityModel<Producto>> {

    @Override
    public EntityModel<Producto> toModel(Producto producto) {
        EntityModel<Producto> modelo = EntityModel.of(producto);

        // Enlace al propio recurso, si tiene identificador persistido.
        if (producto.getId() != null) {
            modelo.add(linkTo(methodOn(ProductoController.class)
                    .obtenerProductoPorId(producto.getId())).withSelfRel());
        }

        // Enlace al catálogo completo.
        modelo.add(linkTo(methodOn(ProductoController.class)
                .listarProductos()).withRel("productos"));

        // Enlace a productos de la misma categoría.
        if (producto.getCategoria() != null && !producto.getCategoria().isBlank()) {
            modelo.add(linkTo(methodOn(ProductoController.class)
                    .listarProductosPorCategoria(producto.getCategoria()))
                    .withRel("categoria"));
        }

        return modelo;
    }

    @Override
    public CollectionModel<EntityModel<Producto>> toCollectionModel(
            Iterable<? extends Producto> productos) {
        // El controlador añade el enlace self específico de cada consulta.
        return RepresentationModelAssembler.super.toCollectionModel(productos)
                .add(linkTo(methodOn(ProductoController.class)
                        .listarProductos()).withRel("productos"));
    }
}
