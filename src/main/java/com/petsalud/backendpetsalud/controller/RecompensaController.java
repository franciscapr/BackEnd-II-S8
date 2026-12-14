package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.dto.RecompensaDto;
import com.petsalud.backendpetsalud.assembler.RecompensaModelAssembler;
import com.petsalud.backendpetsalud.service.UsuarioService;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import java.util.Optional;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import com.petsalud.backendpetsalud.service.RecompensaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/recompensas")
@Tag(name = "Recompensas", description = "Gestión y consulta de puntos de los usuarios de PETSALUD")
public class RecompensaController {

    @Autowired
    private RecompensaService recompensaService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private RecompensaModelAssembler assembler;

    private boolean esAdministrador(Authentication auth) {
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> "ADMIN".equals(a.getAuthority()));
    }

    private boolean esPropietario(Usuario usuario, Authentication auth) {
        return auth != null && auth.isAuthenticated() && usuario != null
                && auth.getName().equals(usuario.getEmail());
    }

    private boolean tienePermisoUsuario(Long usuarioId, Authentication auth) {
        return esAdministrador(auth) || (auth != null && auth.isAuthenticated()
                && usuarioService.obtenerUsuarioPorId(usuarioId)
                    .map(u -> esPropietario(u, auth)).orElse(false));
    }

    @Operation(summary = "Registrar una recompensa",
            description = "Solo el administrador puede asignar una recompensa a un usuario existente. El servicio asigna automáticamente la fecha de registro.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensa registrada correctamente"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido o cuerpo de solicitud incorrecto", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Acceso no autorizado o solicitud rechazada por CSRF", content = @Content)
    })
    @PostMapping(value = "/usuario/{usuarioId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<RecompensaDto>> agregarRecompensa(
            @Parameter(description = "Identificador del usuario beneficiario", example = "1")
            @PathVariable Long usuarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Puntos y descripción de la recompensa. El usuario y la fecha se asignan en el servicio.",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Recompensa.class),
                            examples = @ExampleObject(name = "Recompensa por compra",
                                    value = "{\"puntos\":100,\"descripcion\":\"Puntos por compra de productos\"}")))
            @RequestBody Recompensa recompensa,
            @Parameter(hidden = true) Authentication auth) {
        if (!esAdministrador(auth)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        // Evitar que el cuerpo asigne un ID o relaciones arbitrarias.
        Recompensa datos = Recompensa.builder().puntos(recompensa.getPuntos())
                .descripcion(recompensa.getDescripcion()).build();
        Recompensa nuevaRecompensa = recompensaService.agregarRecompensa(usuarioId, datos);
        return ResponseEntity.ok(assembler.toModel(nuevaRecompensa, auth));
    }

    @Operation(summary = "Obtener recompensa por ID",
            description = "Consulta una recompensa mediante su identificador. Acceso exclusivo del administrador o del usuario beneficiario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensa encontrada correctamente"),
            @ApiResponse(responseCode = "400", description = "Identificador con formato inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Acceso no autorizado", content = @Content),
            @ApiResponse(responseCode = "404", description = "Recompensa no encontrada", content = @Content)
    })
    @GetMapping(value = "/{id}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<RecompensaDto>> obtenerRecompensaPorId(
            @Parameter(description = "Identificador de la recompensa", example = "1")
            @PathVariable Long id,
            @Parameter(hidden = true) Authentication auth) {
        Optional<Recompensa> resultado = recompensaService.obtenerRecompensaPorId(id);
        if (resultado.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Recompensa recompensa = resultado.get();
        if (!esAdministrador(auth) && !esPropietario(recompensa.getUsuario(), auth)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(assembler.toModel(recompensa, auth));
    }

    @Operation(summary = "Listar recompensas por usuario",
            description = "Consulta las recompensas del usuario beneficiario o por un administrador. Si no hay registros, devuelve una colección HAL vacía.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente"),
            @ApiResponse(responseCode = "400", description = "Identificador con formato inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Acceso no autorizado", content = @Content)
    })
    @GetMapping(value = "/usuario/{usuarioId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<RepresentationModel<?>> listarRecompensasPorUsuario(
            @Parameter(description = "Identificador del usuario", example = "1")
            @PathVariable Long usuarioId,
            @Parameter(hidden = true) Authentication auth) {
        if (!tienePermisoUsuario(usuarioId, auth)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        List<Recompensa> recompensas = recompensaService.listarRecompensasPorUsuario(usuarioId);
        return ResponseEntity.ok(assembler.toCollectionModel(recompensas, auth,
                linkTo(methodOn(RecompensaController.class)
                        .listarRecompensasPorUsuario(usuarioId, null)).withSelfRel()));
    }

    @Operation(summary = "Eliminar una recompensa",
            description = "Permite únicamente al administrador eliminar una recompensa mediante su identificador.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Solicitud de eliminación completada", content = @Content),
            @ApiResponse(responseCode = "400", description = "Identificador con formato inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Acceso no autorizado o solicitud rechazada por CSRF", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarRecompensa(
            @Parameter(description = "Identificador de la recompensa", example = "1")
            @PathVariable Long id,
            @Parameter(hidden = true) Authentication auth) {
        if (!esAdministrador(auth)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }
}
