package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.dto.ExpedienteMedicoDto;
import com.petsalud.backendpetsalud.assembler.ExpedienteMedicoModelAssembler;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.MediaTypes;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import com.petsalud.backendpetsalud.service.CitaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
import java.util.Set;

@RestController
@RequestMapping("/api/expedientes")
@Tag(name = "Expedientes Médicos",
        description = "Gestión de registros clínicos, diagnósticos y tratamientos veterinarios")
public class ExpedienteMedicoController {

    @Autowired
    private ExpedienteMedicoService expedienteMedicoService;

    @Autowired
    private CitaService citaService;

    @Autowired
    private ExpedienteMedicoModelAssembler expedienteModelAssembler;

    // Estados que permiten establecer una relación entre veterinario y paciente.
    private static final Set<String> ESTADOS_AUTORIZADOS =
            Set.of("Agendada", "Confirmada", "Atendida", "Completada");

    // SEMANA 8: Listar todos los expedientes médicos.
    @Operation(summary = "Listar todos los expedientes médicos",
            description = "Obtiene el listado general de registros clínicos. Acceso exclusivo para administradores.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente"),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso exclusivo para administradores", content = @Content)
    })
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<RepresentationModel<?>> listarTodosLosExpedientes(
            @Parameter(hidden = true) Authentication authentication) {

        if (!esAdministrador(authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        List<ExpedienteMedico> expedientes =
                expedienteMedicoService.listarTodosLosExpedientes();
        return ResponseEntity.ok(expedienteModelAssembler.toCollectionModel(expedientes, authentication,
                linkTo(methodOn(ExpedienteMedicoController.class).listarTodosLosExpedientes(null)).withSelfRel()));
    }

    // AGREGAR REGISTRO MEDICO
    @Operation(summary = "Agregar un registro médico",
            description = "Registra la descripción, diagnóstico y tratamiento de una mascota. "
                    + "Los administradores y los veterinarios con una cita autorizada pueden realizar esta operación.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Registro médico creado correctamente"),
        @ApiResponse(responseCode = "400", description = "Parámetros faltantes o cuerpo JSON inválido", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Sin autorización sobre el paciente o token CSRF inválido", content = @Content)
    })
    @PostMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<ExpedienteMedicoDto>> agregarRegistro(
            @Parameter(description = "Identificador de la mascota", example = "1")
            @RequestParam Long mascotaId,
            @Parameter(description = "Identificador del veterinario", example = "2")
            @RequestParam Long veterinarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos clínicos del registro. El servidor asigna la fecha y las relaciones.",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ExpedienteMedico.class),
                            examples = @ExampleObject(name = "Control preventivo",
                                    value = "{\"descripcion\":\"Control preventivo\",\"diagnostico\":\"Paciente sano\",\"tratamiento\":\"Seguimiento anual\"}")))
            @RequestBody ExpedienteMedico registro,
            @Parameter(hidden = true) Authentication authentication) {

        // Comprobar permiso para crear el expediente.
        if (!esAdministrador(authentication)) {
            if (!esVeterinario(authentication)
                    || !tieneAsignacion(mascotaId, veterinarioId, authentication)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
        }

        // Aceptar solamente los campos clínicos permitidos.
        ExpedienteMedico registroSeguro = ExpedienteMedico.builder()
                .descripcion(registro.getDescripcion())
                .diagnostico(registro.getDiagnostico())
                .tratamiento(registro.getTratamiento())
                .vacunaAplicada(registro.getVacunaAplicada())
                .resultadoLaboratorio(registro.getResultadoLaboratorio())
                .proximoControl(registro.getProximoControl())
                .proximaVacuna(registro.getProximaVacuna())
                .proximaDesparasitacion(registro.getProximaDesparasitacion())
                .build();

        ExpedienteMedico nuevoRegistro = expedienteMedicoService.agregarRegistro(
                mascotaId, veterinarioId, registroSeguro);
        return ResponseEntity.ok(expedienteModelAssembler.toModel(nuevoRegistro, authentication));
    }

    // OBTENER REGISTRO POR ID
    @Operation(summary = "Obtener un expediente por ID",
            description = "Consulta un registro clínico específico. Disponible para administradores y veterinarios autorizados sobre la mascota.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Registro encontrado correctamente"),
        @ApiResponse(responseCode = "400", description = "Identificador inválido", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Sin permisos para consultar el expediente", content = @Content),
        @ApiResponse(responseCode = "404", description = "Registro no encontrado", content = @Content)
    })
    @GetMapping(value = "/{id}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<ExpedienteMedicoDto>> obtenerRegistroPorId(
            @Parameter(description = "Identificador del registro médico", example = "1")
            @PathVariable Long id,
            @Parameter(hidden = true) Authentication authentication) {

        Optional<ExpedienteMedico> resultado = expedienteMedicoService.obtenerRegistroPorId(id);
        if (resultado.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        ExpedienteMedico registro = resultado.get();
        if (!esAdministrador(authentication)) {
            if (registro.getMascota() == null
                    || !tienePermisoMascota(registro.getMascota().getId(), authentication)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
        }
        return ResponseEntity.ok(expedienteModelAssembler.toModel(registro, authentication));
    }

    // LISTAR REGISTROS POR MASCOTA
    @Operation(summary = "Listar expedientes por mascota",
            description = "Consulta el historial clínico de una mascota. Acceso para administradores y veterinarios con una cita autorizada para ese paciente.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Historial clínico obtenido correctamente"),
        @ApiResponse(responseCode = "400", description = "Identificador inválido", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Sin permisos sobre la mascota", content = @Content)
    })
    @GetMapping(value = "/mascota/{mascotaId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<RepresentationModel<?>> listarRegistrosPorMascota(
            @Parameter(description = "Identificador de la mascota", example = "1")
            @PathVariable Long mascotaId,
            @Parameter(hidden = true) Authentication authentication) {

        if (!tienePermisoMascota(mascotaId, authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        List<ExpedienteMedico> registros = expedienteMedicoService.listarRegistrosPorMascota(mascotaId);
        return ResponseEntity.ok(expedienteModelAssembler.toCollectionModel(registros, authentication,
                linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(mascotaId, null)).withSelfRel()));
    }

    // ELIMINAR REGISTRO MEDICO
    @Operation(summary = "Eliminar un registro médico",
            description = "Elimina un registro clínico por su identificador. Operación exclusiva para administradores.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Solicitud de eliminación procesada sin contenido", content = @Content),
        @ApiResponse(responseCode = "400", description = "Identificador inválido", content = @Content),
        @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
        @ApiResponse(responseCode = "403", description = "Acceso no autorizado o token CSRF inválido", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarRegistro(
            @Parameter(description = "Identificador del registro médico", example = "1")
            @PathVariable Long id,
            @Parameter(hidden = true) Authentication authentication) {

        if (!esAdministrador(authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }

    // METODOS PRIVADOS DE AUTORIZACION
    private boolean esAdministrador(Authentication authentication) {
        return tieneRol(authentication, "ADMIN");
    }

    private boolean esVeterinario(Authentication authentication) {
        return tieneRol(authentication, "VETERINARIO");
    }

    private boolean tieneRol(Authentication authentication, String rol) {
        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                        .anyMatch(authority -> rol.equals(authority.getAuthority()));
    }

    private boolean correspondeAlVeterinario(Usuario veterinario, Authentication authentication) {
        return authentication != null
                && veterinario != null
                && veterinario.getEmail() != null
                && veterinario.getEmail().equals(authentication.getName());
    }

    private boolean citaAutorizaAcceso(Cita cita) {
        return cita.getEstado() != null && ESTADOS_AUTORIZADOS.contains(cita.getEstado());
    }

    // COMPROBAR PERMISO SOBRE UNA MASCOTA
    private boolean tienePermisoMascota(Long mascotaId, Authentication authentication) {
        if (esAdministrador(authentication)) {
            return true;
        }
        if (!esVeterinario(authentication) || mascotaId == null) {
            return false;
        }

        List<Cita> citas = citaService.listarCitasPorMascota(mascotaId);
        return citas.stream().anyMatch(cita ->
                citaAutorizaAcceso(cita)
                && cita.getMascota() != null
                && mascotaId.equals(cita.getMascota().getId())
                && correspondeAlVeterinario(cita.getVeterinario(), authentication));
    }

    // COMPROBAR ASIGNACION E IDENTIDAD DEL PROFESIONAL
    private boolean tieneAsignacion(Long mascotaId, Long veterinarioId, Authentication authentication) {
        if (mascotaId == null || veterinarioId == null) {
            return false;
        }

        List<Cita> citas = citaService.listarCitasPorMascota(mascotaId);
        return citas.stream().anyMatch(cita ->
                citaAutorizaAcceso(cita)
                && cita.getMascota() != null
                && mascotaId.equals(cita.getMascota().getId())
                && cita.getVeterinario() != null
                && veterinarioId.equals(cita.getVeterinario().getId())
                && correspondeAlVeterinario(cita.getVeterinario(), authentication));
    }
}
