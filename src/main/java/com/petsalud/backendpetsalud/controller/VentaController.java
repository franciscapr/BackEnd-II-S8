package com.petsalud.backendpetsalud.controller;
import com.petsalud.backendpetsalud.entity.Sucursal;

import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.dto.VentaDto;
import com.petsalud.backendpetsalud.assembler.VentaModelAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.RepresentationModel;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.VentaService;
import com.petsalud.backendpetsalud.service.UsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/ventas")
@Tag(name = "Ventas", description = "Registro de ventas y consulta del historial comercial de PETSALUD")
public class VentaController {

    @Autowired
    private VentaService ventaService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private VentaModelAssembler ventaModelAssembler;

    // Verificar si el usuario es administrador
    private boolean esAdministrador(Authentication authentication) {
        return authentication.getAuthorities()
                .stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ADMIN"));
    }

    // Verificar si el usuario es cliente
    private boolean esCliente(Authentication authentication) {
        return authentication.getAuthorities()
                .stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("CLIENTE"));
    }

    // Verificar identidad del usuario
    private boolean tienePermisoUsuario(Long usuarioId, Authentication authentication) {
        if (esAdministrador(authentication)) {
            return true;
        }
        if (!esCliente(authentication)) {
            return false;
        }
        Optional<Usuario> usuario = usuarioService.obtenerUsuarioPorId(usuarioId);
        return usuario.map(u -> authentication.getName().equals(u.getEmail()))
                .orElse(false);
    }

    // Verificar propiedad de una venta
    private boolean tienePermisoVenta(Venta venta, Authentication authentication) {
        if (esAdministrador(authentication)) {
            return true;
        }
        if (!esCliente(authentication)) {
            return false;
        }
        return venta.getUsuario() != null
                && authentication.getName().equals(venta.getUsuario().getEmail());
    }

    // Realizar una venta
    @Operation(summary = "Registrar una venta",
            description = "Registra una venta para un usuario autorizado. El servicio valida los productos y su stock, calcula el total, asigna la fecha y descuenta el inventario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta registrada correctamente"),
            @ApiResponse(responseCode = "400", description = "Parámetros faltantes o cuerpo JSON incorrecto", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Acceso no autorizado o solicitud rechazada por CSRF", content = @Content)
    })
    @PostMapping
    public ResponseEntity<EntityModel<VentaDto>> realizarVenta(
            @Parameter(description = "Identificador del usuario comprador", example = "1")
            @RequestParam Long usuarioId,
            @Parameter(description = "Sucursal de la venta", example = "VINA_DEL_MAR")
            @RequestParam(required = false) Sucursal sucursal,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Lista de identificadores de los productos que se venderán.",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(type = "integer", format = "int64")),
                            examples = @ExampleObject(name = "Compra de dos productos", value = "[1, 2]")))
            @RequestBody List<Long> productosIds,
            @Parameter(hidden = true) Authentication authentication) {

        if (!tienePermisoUsuario(usuarioId, authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Venta nuevaVenta = sucursal == null
                ? ventaService.realizarVenta(usuarioId, productosIds)
                : ventaService.realizarVenta(usuarioId, productosIds, sucursal);
        return ResponseEntity.ok(ventaModelAssembler.toModel(nuevaVenta, authentication));
    }

    // Consultar una venta por ID
    @Operation(summary = "Obtener una venta por ID",
            description = "Consulta una venta existente. Los administradores pueden consultar cualquier venta y los clientes solamente sus propias ventas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta encontrada correctamente"),
            @ApiResponse(responseCode = "400", description = "Identificador con formato inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos para consultar la venta", content = @Content),
            @ApiResponse(responseCode = "404", description = "Venta no encontrada", content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<VentaDto>> obtenerVentaPorId(
            @Parameter(description = "Identificador de la venta", example = "1")
            @PathVariable Long id,
            @Parameter(hidden = true) Authentication authentication) {

        Optional<Venta> venta = ventaService.obtenerVentaPorId(id);
        if (venta.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (!tienePermisoVenta(venta.get(), authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(ventaModelAssembler.toModel(venta.get(), authentication));
    }

    // Listar ventas de un usuario
    @Operation(summary = "Listar ventas por usuario",
            description = "Consulta el historial de compras de un usuario. Disponible para administradores y para el cliente propietario del historial.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente; puede estar vacío"),
            @ApiResponse(responseCode = "400", description = "Identificador con formato inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos para consultar el historial", content = @Content)
    })
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<RepresentationModel<?>> listarVentasPorUsuario(
            @Parameter(description = "Identificador del usuario comprador", example = "1")
            @PathVariable Long usuarioId,
            @Parameter(hidden = true) Authentication authentication) {

        if (!tienePermisoUsuario(usuarioId, authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        List<Venta> ventas = ventaService.listarVentasPorUsuario(usuarioId);
        return ResponseEntity.ok(ventaModelAssembler.toCollectionModel(ventas, authentication,
                linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId, null)).withSelfRel()));
    }

    // Listar todas las ventas
    @Operation(summary = "Listar todas las ventas",
            description = "Obtiene el listado general de ventas registradas en PETSALUD. Acceso exclusivo para administradores, según SecurityConfig.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente; puede estar vacío"),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para administradores", content = @Content)
    })
    @GetMapping
    public ResponseEntity<RepresentationModel<?>> listarTodasLasVentas(
            @Parameter(hidden = true) Authentication authentication) {
        List<Venta> ventas = ventaService.listarTodasLasVentas();
        return ResponseEntity.ok(ventaModelAssembler.toCollectionModel(ventas, authentication,
                linkTo(methodOn(VentaController.class).listarTodasLasVentas(null)).withSelfRel()));
    }
}
