package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.dto.NotificacionDto;
import com.petsalud.backendpetsalud.assembler.NotificacionModelAssembler;
import com.petsalud.backendpetsalud.service.NotificacionService;
import com.petsalud.backendpetsalud.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Optional;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/notificaciones")
@Tag(name = "Notificaciones", description = "Gestión y consulta de notificaciones de PETSALUD")
public class NotificacionController {
    @Autowired private NotificacionService notificacionService;
    @Autowired private UsuarioService usuarioService;
    @Autowired private NotificacionModelAssembler assembler;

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

    @Operation(summary = "Enviar una notificación", description = "Solo el administrador puede registrar una notificación para un usuario. La fecha y el estado inicial se asignan en el servicio.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Operación completada"),
        @ApiResponse(responseCode = "400", description = "Identificador o solicitud inválida", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso no autorizado o solicitud rechazada por seguridad", content = @Content)
    })
    @PostMapping(value = "/usuario/{usuarioId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<NotificacionDto>> enviarNotificacion(
            @Parameter(description = "Identificador del destinatario", example = "1")
            @PathVariable Long usuarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Mensaje y tipo de notificación", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Notificacion.class),
                            examples = @ExampleObject(name = "Recordatorio",
                                    value = "{\"mensaje\":\"Recuerda tu cita veterinaria\",\"tipo\":\"Recordatorio\"}")))
            @RequestBody Notificacion notificacion,
            @Parameter(hidden = true) Authentication auth) {
        if (!esAdministrador(auth)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        // Solo admitir campos que corresponden a la creación del mensaje.
        Notificacion datos = Notificacion.builder().mensaje(notificacion.getMensaje())
                .tipo(notificacion.getTipo()).build();
        return ResponseEntity.ok(assembler.toModel(
                notificacionService.enviarNotificacion(usuarioId, datos), auth));
    }

    @Operation(summary = "Consultar notificación por ID", description = "Acceso exclusivo del destinatario o administrador.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Operación completada"),
        @ApiResponse(responseCode = "400", description = "Identificador o solicitud inválida", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso no autorizado o solicitud rechazada por seguridad", content = @Content),
        @ApiResponse(responseCode = "404", description = "Notificación no encontrada", content = @Content)
    })
    @GetMapping(value = "/{id}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<NotificacionDto>> obtenerNotificacionPorId(
            @Parameter(description = "Identificador de la notificación", example = "1")
            @PathVariable Long id, @Parameter(hidden = true) Authentication auth) {
        Optional<Notificacion> resultado = notificacionService.obtenerNotificacionPorId(id);
        if (resultado.isEmpty()) return ResponseEntity.notFound().build();
        Notificacion n = resultado.get();
        if (!esAdministrador(auth) && !esPropietario(n.getUsuario(), auth)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(assembler.toModel(n, auth));
    }

    @Operation(summary = "Listar notificaciones del usuario", description = "El administrador o destinatario puede consultar el listado. Si no hay resultados, devuelve una colección HAL vacía.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Operación completada"),
        @ApiResponse(responseCode = "400", description = "Identificador o solicitud inválida", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso no autorizado o solicitud rechazada por seguridad", content = @Content)
    })
    @GetMapping(value = "/usuario/{usuarioId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<RepresentationModel<?>> listarNotificacionesPorUsuario(
            @Parameter(description = "Identificador del destinatario", example = "1")
            @PathVariable Long usuarioId, @Parameter(hidden = true) Authentication auth) {
        if (!tienePermisoUsuario(usuarioId, auth)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        List<Notificacion> notificaciones = notificacionService.listarNotificacionesPorUsuario(usuarioId);
        return ResponseEntity.ok(assembler.toCollectionModel(notificaciones, auth,
                linkTo(methodOn(NotificacionController.class)
                        .listarNotificacionesPorUsuario(usuarioId, null)).withSelfRel()));
    }

    @Operation(summary = "Listar notificaciones no leídas", description = "El administrador o destinatario puede consultar el listado. Si no hay resultados, devuelve una colección HAL vacía.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Operación completada"),
        @ApiResponse(responseCode = "400", description = "Identificador o solicitud inválida", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso no autorizado o solicitud rechazada por seguridad", content = @Content)
    })
    @GetMapping(value = "/usuario/{usuarioId}/no-leidas", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<RepresentationModel<?>> listarNotificacionesNoLeidas(
            @Parameter(description = "Identificador del destinatario", example = "1")
            @PathVariable Long usuarioId, @Parameter(hidden = true) Authentication auth) {
        if (!tienePermisoUsuario(usuarioId, auth)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        List<Notificacion> notificaciones = notificacionService.listarNotificacionesNoLeidas(usuarioId);
        return ResponseEntity.ok(assembler.toCollectionModel(notificaciones, auth,
                linkTo(methodOn(NotificacionController.class)
                        .listarNotificacionesNoLeidas(usuarioId, null)).withSelfRel()));
    }

    @Operation(summary = "Marcar una notificación como leída", description = "El destinatario o administrador puede marcar una notificación existente como leída.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Notificación marcada como leída", content = @Content),
        @ApiResponse(responseCode = "400", description = "Identificador o solicitud inválida", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso no autorizado o solicitud rechazada por seguridad", content = @Content),
        @ApiResponse(responseCode = "404", description = "Notificación no encontrada", content = @Content)
    })
    @PutMapping("/{id}/leida")
    public ResponseEntity<Void> marcarComoLeida(
            @Parameter(description = "Identificador de la notificación", example = "1")
            @PathVariable Long id, @Parameter(hidden = true) Authentication auth) {
        Optional<Notificacion> resultado = notificacionService.obtenerNotificacionPorId(id);
        if (resultado.isEmpty()) return ResponseEntity.notFound().build();
        if (!esAdministrador(auth) && !esPropietario(resultado.get().getUsuario(), auth)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        notificacionService.marcarComoLeida(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Eliminar una notificación", description = "Solo el administrador puede eliminar notificaciones.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Solicitud de eliminación completada", content = @Content),
        @ApiResponse(responseCode = "400", description = "Identificador o solicitud inválida", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso no autorizado o solicitud rechazada por seguridad", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarNotificacion(
            @Parameter(description = "Identificador de la notificación", example = "1")
            @PathVariable Long id, @Parameter(hidden = true) Authentication auth) {
        if (!esAdministrador(auth)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        notificacionService.eliminarNotificacion(id);
        return ResponseEntity.noContent().build();
    }
}
