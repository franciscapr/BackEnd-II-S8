package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.assembler.ProductoModelAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.MediaTypes;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import com.petsalud.backendpetsalud.service.ProductoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Gestión del catálogo, categorías y stock de productos PETSALUD")
public class ProductoController {

    @Autowired
    private ProductoService productoService;

    @Autowired
    private ProductoModelAssembler productoModelAssembler;

    private static final String EJEMPLO_PRODUCTO = """
            {
                "nombre": "Alimento para perros",
                "descripcion": "Alimento seco para perros adultos de 3 kg",
                "precio": 12990,
                "stock": 20,
                "categoria": "Alimentación"
            }
            """;

    @Operation(summary = "Agregar un producto",
            description = "Registra un producto en el catálogo. El servicio comprueba que no exista otro producto con el mismo nombre.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true, description = "Datos del nuevo producto",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Producto.class),
                            examples = @ExampleObject(name = "Nuevo producto", value = EJEMPLO_PRODUCTO))))
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Producto registrado correctamente"),
        @ApiResponse(responseCode = "400", description = "Cuerpo de solicitud ausente o inválido", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solicitud rechazada, por ejemplo por CSRF", content = @Content),
        @ApiResponse(responseCode = "500", description = "Error interno, incluida una excepción de negocio no controlada")
    })
    @PostMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<Producto>> agregarProducto(@RequestBody Producto producto) {
        Producto nuevoProducto = productoService.agregarProducto(producto);
        return ResponseEntity.ok(productoModelAssembler.toModel(nuevoProducto));
    }

    @Operation(summary = "Obtener un producto por ID",
            description = "Consulta el detalle de un producto específico del catálogo, con enlaces al recurso y al catálogo.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Producto encontrado"),
        @ApiResponse(responseCode = "400", description = "Identificador con formato inválido", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "404", description = "Producto no encontrado", content = @Content)
    })
    @GetMapping(value = "/{id}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<Producto>> obtenerProductoPorId(
            @Parameter(description = "Identificador del producto", example = "1")
            @PathVariable Long id) {
        return productoService.obtenerProductoPorId(id)
                .map(productoModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Actualizar un producto",
            description = "Modifica el nombre, descripción, precio, stock y categoría de un producto existente.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true, description = "Datos actualizados del producto",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Producto.class),
                            examples = @ExampleObject(name = "Actualizar producto", value = EJEMPLO_PRODUCTO))))
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Producto actualizado correctamente"),
        @ApiResponse(responseCode = "400", description = "Identificador o cuerpo de solicitud inválido", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solicitud rechazada, por ejemplo por CSRF", content = @Content),
        @ApiResponse(responseCode = "500", description = "Error interno, incluida una excepción de negocio no controlada")
    })
    @PutMapping(value = "/{id}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<Producto>> actualizarProducto(
            @Parameter(description = "Identificador del producto que se actualizará", example = "1")
            @PathVariable Long id, @RequestBody Producto producto) {
        Producto productoActualizado = productoService.actualizarProducto(id, producto);
        return ResponseEntity.ok(productoModelAssembler.toModel(productoActualizado));
    }

    @Operation(summary = "Eliminar un producto",
            description = "Solicita la eliminación del producto indicado por su identificador.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Solicitud de eliminación completada", content = @Content),
        @ApiResponse(responseCode = "400", description = "Identificador con formato inválido", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Solicitud rechazada, por ejemplo por CSRF", content = @Content),
        @ApiResponse(responseCode = "500", description = "Error interno durante la eliminación")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarProducto(
            @Parameter(description = "Identificador del producto que se eliminará", example = "1")
            @PathVariable Long id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Listar todos los productos",
            description = "Obtiene el catálogo completo de productos registrados en PETSALUD, con enlaces HATEOAS.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de productos obtenido correctamente"),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content)
    })
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductos() {
        List<Producto> productos = productoService.listarProductos();
        return ResponseEntity.ok(productoModelAssembler.toCollectionModel(productos)
                .add(linkTo(methodOn(ProductoController.class).listarProductos()).withSelfRel()));
    }

    @Operation(summary = "Listar productos por categoría",
            description = "Filtra los productos por la categoría indicada.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente, incluso si está vacío"),
        @ApiResponse(responseCode = "400", description = "Parámetro de categoría ausente", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content)
    })
    @GetMapping(value = "/categoria", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosPorCategoria(
            @Parameter(description = "Categoría de los productos", example = "Alimentación")
            @RequestParam String categoria) {
        List<Producto> productos = productoService.listarProductosPorCategoria(categoria);
        return ResponseEntity.ok(productoModelAssembler.toCollectionModel(productos)
                .add(linkTo(methodOn(ProductoController.class).listarProductosPorCategoria(categoria)).withSelfRel()));
    }

    @Operation(summary = "Listar productos con stock bajo",
            description = "Obtiene los productos cuyo stock es estrictamente inferior a la cantidad indicada.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente, incluso si está vacío"),
        @ApiResponse(responseCode = "400", description = "Cantidad ausente o con formato inválido", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content)
    })
    @GetMapping(value = "/stock-bajo", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosConStockBajo(
            @Parameter(description = "Umbral de stock expresado en unidades", example = "5")
            @RequestParam Integer cantidad) {
        List<Producto> productos = productoService.listarProductosConStockBajo(cantidad);
        return ResponseEntity.ok(productoModelAssembler.toCollectionModel(productos)
                .add(linkTo(methodOn(ProductoController.class).listarProductosConStockBajo(cantidad)).withSelfRel()));
    }
}
