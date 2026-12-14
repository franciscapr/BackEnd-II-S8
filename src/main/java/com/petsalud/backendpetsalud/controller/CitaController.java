package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.dto.CitaDto;
import com.petsalud.backendpetsalud.assembler.CitaModelAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.MediaTypes;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;

import com.petsalud.backendpetsalud.service.CitaService;
import com.petsalud.backendpetsalud.service.MascotaService;
import com.petsalud.backendpetsalud.service.UsuarioService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

// Documentación OpenAPI
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas Médicas",
     description = "Gestión de agendamiento, consultas, actualización y cancelación de citas veterinarias")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private CitaModelAssembler citaModelAssembler;


    // SEMANA 8: Listar todas las citas

    @Operation(
        summary = "Listar todas las citas médicas",
        description = "Obtiene todas las citas registradas en PETSALUD. Acceso exclusivo para administradores."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
            description = "Listado obtenido correctamente"),
        @ApiResponse(responseCode = "401",
            description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403",
            description = "Acceso exclusivo para administradores", content = @Content)
    })
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<CollectionModel<EntityModel<CitaDto>>> listarTodasLasCitas(
            @Parameter(hidden = true)
            Authentication authentication) {

        // Solamente administradores
        if (!esAdministrador(authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        List<Cita> citas = citaService.listarTodasLasCitas();

        return ResponseEntity.ok(citaModelAssembler.toCollectionModel(citas, authentication,
                linkTo(methodOn(CitaController.class).listarTodasLasCitas(null)).withSelfRel()));
    }

    // AGENDAR CITA

    @Operation(
        summary = "Agendar una cita médica",
        description = "Registra una cita para una mascota con un veterinario. El administrador o propietario autorizado puede agendar una cita, sujeta a las validaciones del servicio."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
            description = "Cita agendada correctamente"),
        @ApiResponse(responseCode = "500", description = "Error interno o excepción de negocio no controlada"),
        @ApiResponse(responseCode = "400",
            description = "Parámetros faltantes, tipo incorrecto o formato de fecha inválido", content = @Content),
        @ApiResponse(responseCode = "401",
            description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403",
            description = "Sin permisos sobre la mascota o token CSRF inválido o ausente", content = @Content)
    })
    @PostMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<CitaDto>> agendarCita(
            @Parameter(description = "Identificador de la mascota", example = "1")
            @RequestParam Long mascotaId,
            @Parameter(description = "Identificador del veterinario", example = "2")
            @RequestParam Long veterinarioId,
            @Parameter(description = "Fecha y hora futura local en formato ISO 8601, sin zona horaria", example = "2027-01-15T10:30:00")
            @RequestParam String fechaHora,
            @Parameter(description = "Motivo de la consulta veterinaria", example = "Control preventivo")
            @RequestParam String motivo,
            @Parameter(hidden = true)
            Authentication authentication) {

        // Comprobar permiso sobre la mascota

        if (!tienePermisoMascota(
                mascotaId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        // Validar formato de fecha

        LocalDateTime fechaHoraParsed;

        try {

            fechaHoraParsed =
                    LocalDateTime.parse(fechaHora);

        } catch (DateTimeParseException excepcion) {

            return ResponseEntity.badRequest().build();
        }

        Cita nuevaCita = citaService.agendarCita(
                mascotaId,
                veterinarioId,
                fechaHoraParsed,
                motivo);

        return ResponseEntity.ok(citaModelAssembler.toModel(nuevaCita, authentication));
    }


    // OBTENER CITA POR ID

    @Operation(
        summary = "Obtener una cita por ID",
        description = "Consulta una cita. Acceso para administradores, propietarios y veterinarios asignados."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
            description = "Cita encontrada correctamente"),
        @ApiResponse(responseCode = "400",
            description = "Identificador con formato inválido", content = @Content),
        @ApiResponse(responseCode = "401",
            description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403",
            description = "Sin permisos para consultar la cita", content = @Content),
        @ApiResponse(responseCode = "404",
            description = "Cita no encontrada", content = @Content)
    })
    @GetMapping(value = "/{id}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<CitaDto>> obtenerCitaPorId(
            @Parameter(description = "Identificador de la cita", example = "1")
            @PathVariable Long id,
            @Parameter(hidden = true)
            Authentication authentication) {

        Optional<Cita> resultado =
                citaService.obtenerCitaPorId(id);

        if (resultado.isEmpty()) {

            return ResponseEntity.notFound().build();
        }

        Cita cita = resultado.get();

        if (!tienePermisoCita(cita, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        return ResponseEntity.ok(citaModelAssembler.toModel(cita, authentication));
    }


    // ACTUALIZAR ESTADO DE CITA

    @Operation(
        summary = "Actualizar el estado de una cita",
        description = "Permite modificar el estado de una cita a administradores y veterinarios asignados."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
            description = "Estado actualizado correctamente"),
        @ApiResponse(responseCode = "500", description = "Error interno o excepción de negocio no controlada"),
        @ApiResponse(responseCode = "400",
            description = "Parámetros faltantes o identificador con formato inválido", content = @Content),
        @ApiResponse(responseCode = "401",
            description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403",
            description = "Sin permisos para modificar la cita o token CSRF inválido o ausente", content = @Content),
        @ApiResponse(responseCode = "404",
            description = "Cita no encontrada", content = @Content)
    })
    @PutMapping(value = "/{id}/estado", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<CitaDto>> actualizarEstadoCita(
            @Parameter(description = "Identificador de la cita", example = "1")
            @PathVariable Long id,
            @Parameter(description = "Nuevo estado de la cita", example = "Confirmada",
                schema = @Schema(allowableValues = {"Agendada", "Confirmada", "Atendida", "Completada", "Cancelada"}))
            @RequestParam String estado,
            @Parameter(hidden = true)
            Authentication authentication) {

        // Solamente veterinarios y administradores

        if (!esAdministrador(authentication)
                && !esVeterinario(authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        Optional<Cita> resultado =
                citaService.obtenerCitaPorId(id);

        if (resultado.isEmpty()) {

            return ResponseEntity.notFound().build();
        }

        Cita cita = resultado.get();

        // Verificar profesional asignado

        if (!tienePermisoCita(cita, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        Cita citaActualizada =
                citaService.actualizarEstadoCita(
                        id, estado);

        return ResponseEntity.ok(citaModelAssembler.toModel(citaActualizada, authentication));
    }


    // CANCELAR CITA

    @Operation(
        summary = "Cancelar una cita médica",
        description = "Elimina una cita existente. Acceso para administradores, propietarios y veterinarios asignados."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204",
            description = "Cita cancelada correctamente", content = @Content),
        @ApiResponse(responseCode = "400",
            description = "Identificador con formato inválido", content = @Content),
        @ApiResponse(responseCode = "401",
            description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403",
            description = "Sin permisos para cancelar la cita o token CSRF inválido o ausente", content = @Content),
        @ApiResponse(responseCode = "404",
            description = "Cita no encontrada", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelarCita(
            @Parameter(description = "Identificador de la cita", example = "1")
            @PathVariable Long id,
            @Parameter(hidden = true)
            Authentication authentication) {

        Optional<Cita> resultado =
                citaService.obtenerCitaPorId(id);

        if (resultado.isEmpty()) {

            return ResponseEntity.notFound().build();
        }

        Cita cita = resultado.get();

        if (!tienePermisoCita(cita, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        citaService.cancelarCita(id);

        return ResponseEntity.noContent().build();
    }


    // LISTAR CITAS POR MASCOTA

    @Operation(
        summary = "Listar citas por mascota",
        description = "Consulta las citas asociadas a una mascota. Acceso para administradores y propietarios autorizados."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
            description = "Listado obtenido correctamente"),
        @ApiResponse(responseCode = "400",
            description = "Identificador con formato inválido", content = @Content),
        @ApiResponse(responseCode = "401",
            description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403",
            description = "Sin permisos sobre la mascota", content = @Content)
    })
    @GetMapping(value = "/mascota/{mascotaId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<CollectionModel<EntityModel<CitaDto>>> listarCitasPorMascota(
            @Parameter(description = "Identificador de la mascota", example = "1")
            @PathVariable Long mascotaId,
            @Parameter(hidden = true)
            Authentication authentication) {

        if (!tienePermisoMascota(
                mascotaId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        List<Cita> citas =
                citaService.listarCitasPorMascota(
                        mascotaId);

        return ResponseEntity.ok(citaModelAssembler.toCollectionModel(citas, authentication,
                linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId, null)).withSelfRel()));
    }


    // LISTAR CITAS POR VETERINARIO

    @Operation(
        summary = "Listar citas por veterinario",
        description = "Consulta la agenda de un veterinario. Acceso para administradores y el profesional correspondiente."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
            description = "Agenda obtenida correctamente"),
        @ApiResponse(responseCode = "400",
            description = "Identificador con formato inválido", content = @Content),
        @ApiResponse(responseCode = "401",
            description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403",
            description = "Sin permisos para consultar la agenda", content = @Content)
    })
    @GetMapping(value = "/veterinario/{veterinarioId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<CollectionModel<EntityModel<CitaDto>>>
            listarCitasPorVeterinario(
                    @Parameter(description = "Identificador del veterinario", example = "2")
                    @PathVariable Long veterinarioId,
                    @Parameter(hidden = true)
                    Authentication authentication) {

        if (!tienePermisoVeterinario(
                veterinarioId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        List<Cita> citas =
                citaService.listarCitasPorVeterinario(
                        veterinarioId);

        return ResponseEntity.ok(citaModelAssembler.toCollectionModel(citas, authentication,
                linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId, null)).withSelfRel()));
    }


    // LISTAR CITAS ENTRE FECHAS

    @Operation(
        summary = "Listar citas entre fechas",
        description = "Consulta las citas registradas dentro de un intervalo de fechas. Acceso exclusivo para administradores."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200",
            description = "Listado obtenido correctamente"),
        @ApiResponse(responseCode = "400",
            description = "Formato o intervalo de fechas inválido, o parámetros faltantes", content = @Content),
        @ApiResponse(responseCode = "401",
            description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403",
            description = "Acceso exclusivo para administradores", content = @Content)
    })
    @GetMapping(value = "/entre-fechas", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<CollectionModel<EntityModel<CitaDto>>> listarCitasEntreFechas(
            @Parameter(description = "Inicio del intervalo en formato ISO 8601 local", example = "2027-01-01T00:00:00")
            @RequestParam String inicio,
            @Parameter(description = "Fin del intervalo en formato ISO 8601 local", example = "2027-01-31T23:59:59")
            @RequestParam String fin,
            @Parameter(hidden = true)
            Authentication authentication) {

        // Solamente administradores

        if (!esAdministrador(authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        LocalDateTime inicioParsed;
        LocalDateTime finParsed;

        try {

            inicioParsed = LocalDateTime.parse(inicio);
            finParsed = LocalDateTime.parse(fin);

        } catch (DateTimeParseException excepcion) {

            return ResponseEntity.badRequest().build();
        }

        if (inicioParsed.isAfter(finParsed)) {

            return ResponseEntity.badRequest().build();
        }

        List<Cita> citas =
                citaService.listarCitasEntreFechas(
                        inicioParsed, finParsed);

        return ResponseEntity.ok(citaModelAssembler.toCollectionModel(citas, authentication,
                linkTo(methodOn(CitaController.class).listarCitasEntreFechas(inicio, fin, null)).withSelfRel()));
    }


    // METODOS PRIVADOS DE AUTORIZACION

    private boolean esAdministrador(
            Authentication authentication) {

        return tieneRol(authentication, "ADMIN");
    }


    private boolean esCliente(
            Authentication authentication) {

        return tieneRol(authentication, "CLIENTE");
    }


    private boolean esVeterinario(
            Authentication authentication) {

        return tieneRol(authentication, "VETERINARIO");
    }


    private boolean tieneRol(
            Authentication authentication,
            String rol) {

        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                rol.equals(
                                        authority.getAuthority()));
    }


    // COMPROBAR IDENTIDAD DEL USUARIO

    private boolean correspondeAlUsuario(
            Usuario usuario,
            Authentication authentication) {

        return authentication != null
                && usuario != null
                && usuario.getEmail() != null
                && usuario.getEmail()
                        .equals(authentication.getName());
    }


    // COMPROBAR PROPIEDAD DE LA MASCOTA

    private boolean tienePermisoMascota(
            Long mascotaId,
            Authentication authentication) {

        if (esAdministrador(authentication)) {

            return true;
        }

        if (!esCliente(authentication)) {

            return false;
        }

        Optional<Mascota> resultado =
                mascotaService.obtenerMascotaPorId(
                        mascotaId);

        return resultado.map(mascota ->
                correspondeAlUsuario(
                        mascota.getPropietario(),
                        authentication))
                .orElse(false);
    }


    // COMPROBAR PERMISO SOBRE UNA CITA

    private boolean tienePermisoCita(
            Cita cita,
            Authentication authentication) {

        if (esAdministrador(authentication)) {

            return true;
        }

        // Cliente: comprobar propietario de mascota

        if (esCliente(authentication)) {

            return cita.getMascota() != null
                    && correspondeAlUsuario(
                            cita.getMascota()
                                    .getPropietario(),
                            authentication);
        }

        // Veterinario: comprobar profesional asignado

        if (esVeterinario(authentication)) {

            return correspondeAlUsuario(
                    cita.getVeterinario(),
                    authentication);
        }

        return false;
    }


    // COMPROBAR PROPIEDAD DE AGENDA VETERINARIA

    private boolean tienePermisoVeterinario(
            Long veterinarioId,
            Authentication authentication) {

        if (esAdministrador(authentication)) {

            return true;
        }

        if (!esVeterinario(authentication)) {

            return false;
        }

        Optional<Usuario> resultado =
                usuarioService.obtenerUsuarioPorId(
                        veterinarioId);

        return resultado.map(usuario ->
                correspondeAlUsuario(
                        usuario, authentication))
                .orElse(false);
    }
}
