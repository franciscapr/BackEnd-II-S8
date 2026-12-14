package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.dto.MascotaDto;
import com.petsalud.backendpetsalud.assembler.MascotaModelAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.RepresentationModel;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.MascotaService;
import com.petsalud.backendpetsalud.service.UsuarioService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas", description = "Registro, consulta, actualización y eliminación de mascotas de PETSALUD.")
public class MascotaController {

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private MascotaModelAssembler mascotaModelAssembler;

    // Verificar si el usuario es administrador
    private boolean esAdministrador(Authentication authentication) {
        return authentication.getAuthorities()
                .stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("ADMIN"));
    }

    // Verificar si el usuario tiene rol CLIENTE
    private boolean esCliente(Authentication authentication) {
        return authentication.getAuthorities()
                .stream()
                .anyMatch(autoridad -> autoridad.getAuthority().equals("CLIENTE"));
    }

    // Verificar acceso mediante la identidad del propietario
    private boolean tienePermisoPropietario(Long propietarioId,
                                             Authentication authentication) {
        if (esAdministrador(authentication)) {
            return true;
        }
        if (!esCliente(authentication)) {
            return false;
        }
        Optional<Usuario> propietario = usuarioService.obtenerUsuarioPorId(propietarioId);
        return propietario
                .map(usuario -> authentication.getName().equals(usuario.getEmail()))
                .orElse(false);
    }

    // Verificar propiedad de una mascota
    private boolean tienePermisoMascota(Mascota mascota,
                                        Authentication authentication) {
        if (esAdministrador(authentication)) {
            return true;
        }
        if (!esCliente(authentication)) {
            return false;
        }
        return mascota.getPropietario() != null
                && authentication.getName().equals(mascota.getPropietario().getEmail());
    }

    // Registrar mascota
    @Operation(summary = "Registrar una mascota",
            description = "Registra una mascota asociada a un propietario. Acceso para administradores y el cliente propietario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota registrada correctamente"),
            @ApiResponse(responseCode = "400", description = "Identificador o cuerpo de solicitud inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre el propietario o token CSRF inválido", content = @Content)
    })
    @PostMapping("/propietario/{propietarioId}")
    public ResponseEntity<EntityModel<MascotaDto>> registrarMascota(
            @Parameter(description = "Identificador del propietario", example = "1")
            @PathVariable Long propietarioId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos de la mascota que se desea registrar", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Mascota.class),
                            examples = @ExampleObject(value = "{\"nombre\":\"Luna\",\"especie\":\"Canina\",\"raza\":\"Mestiza\",\"fechaNacimiento\":\"2023-05-10\",\"sexo\":\"Hembra\"}")))
            @RequestBody Mascota mascota,
            @Parameter(hidden = true) Authentication authentication) {

        if (!tienePermisoPropietario(propietarioId, authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Mascota nuevaMascota = mascotaService.registrarMascota(mascota, propietarioId);
        return ResponseEntity.ok(mascotaModelAssembler.toModel(nuevaMascota, authentication));
    }

    // Consultar mascota por ID
    @Operation(summary = "Obtener una mascota por ID",
            description = "Consulta una mascota existente. Acceso para administradores y su propietario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota encontrada correctamente"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos para consultar la mascota", content = @Content),
            @ApiResponse(responseCode = "404", description = "Mascota no encontrada", content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<MascotaDto>> obtenerMascotaPorId(
            @Parameter(description = "Identificador de la mascota", example = "1")
            @PathVariable Long id,
            @Parameter(hidden = true) Authentication authentication) {

        Optional<Mascota> mascota = mascotaService.obtenerMascotaPorId(id);
        if (mascota.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (!tienePermisoMascota(mascota.get(), authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(mascotaModelAssembler.toModel(mascota.get(), authentication));
    }

    // Actualizar mascota
    @Operation(summary = "Actualizar los datos de una mascota",
            description = "Modifica los datos de una mascota existente, previa verificación de los permisos del usuario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota actualizada correctamente"),
            @ApiResponse(responseCode = "400", description = "Identificador o cuerpo de solicitud inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos para actualizar o token CSRF inválido", content = @Content),
            @ApiResponse(responseCode = "404", description = "Mascota no encontrada", content = @Content)
    })
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<MascotaDto>> actualizarMascota(
            @Parameter(description = "Identificador de la mascota", example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos actualizados de la mascota", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Mascota.class),
                            examples = @ExampleObject(value = "{\"nombre\":\"Luna\",\"especie\":\"Canina\",\"raza\":\"Mestiza\",\"fechaNacimiento\":\"2023-05-10\",\"sexo\":\"Hembra\"}")))
            @RequestBody Mascota mascota,
            @Parameter(hidden = true) Authentication authentication) {

        Optional<Mascota> mascotaExistente = mascotaService.obtenerMascotaPorId(id);
        if (mascotaExistente.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (!tienePermisoMascota(mascotaExistente.get(), authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Mascota mascotaActualizada = mascotaService.actualizarMascota(id, mascota);
        return ResponseEntity.ok(mascotaModelAssembler.toModel(mascotaActualizada, authentication));
    }

    // Eliminar mascota
    @Operation(summary = "Eliminar una mascota",
            description = "Elimina una mascota existente. Acceso para administradores y su propietario.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mascota eliminada correctamente", content = @Content),
            @ApiResponse(responseCode = "400", description = "Identificador inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos para eliminar o token CSRF inválido", content = @Content),
            @ApiResponse(responseCode = "404", description = "Mascota no encontrada", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarMascota(
            @Parameter(description = "Identificador de la mascota", example = "1")
            @PathVariable Long id,
            @Parameter(hidden = true) Authentication authentication) {

        Optional<Mascota> mascota = mascotaService.obtenerMascotaPorId(id);
        if (mascota.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (!tienePermisoMascota(mascota.get(), authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        mascotaService.eliminarMascota(id);
        return ResponseEntity.noContent().build();
    }

    // Listar mascotas por propietario
    @Operation(summary = "Listar mascotas por propietario",
            description = "Obtiene las mascotas asociadas a un propietario. Acceso para administradores y el cliente correspondiente.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente, puede estar vacío"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos sobre el propietario", content = @Content)
    })
    @GetMapping("/propietario/{propietarioId}")
    public ResponseEntity<RepresentationModel<?>> listarMascotasPorPropietario(
            @Parameter(description = "Identificador del propietario", example = "1")
            @PathVariable Long propietarioId,
            @Parameter(hidden = true) Authentication authentication) {

        if (!tienePermisoPropietario(propietarioId, authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        List<Mascota> mascotas = mascotaService.listarMascotasPorPropietario(propietarioId);
        return ResponseEntity.ok(mascotaModelAssembler.toCollectionModel(mascotas, authentication,
                linkTo(methodOn(MascotaController.class)
                        .listarMascotasPorPropietario(propietarioId, null)).withSelfRel()));
    }
}
