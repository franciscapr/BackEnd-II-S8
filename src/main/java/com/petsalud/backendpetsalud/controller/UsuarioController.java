package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.dto.UsuarioDto;
import com.petsalud.backendpetsalud.assembler.UsuarioModelAssembler;
import com.petsalud.backendpetsalud.service.UsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.RepresentationModel;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Registro de clientes y administración de usuarios de PETSALUD")
public class UsuarioController {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private UsuarioModelAssembler assembler;

    // Registro público de clientes
    @Operation(
            summary = "Registrar un usuario",
            description = "Registra un cliente nuevo. El servicio cifra la contraseña con BCrypt "
                    + "y asigna el rol CLIENTE. No requiere HTTP Basic, pero mantiene la protección CSRF. "
                    + "Los enlaces a recursos propios se pueden seguir después de autenticarse.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario registrado correctamente"),
            @ApiResponse(responseCode = "400", description = "Cuerpo JSON ausente o incorrecto", content = @Content),
            @ApiResponse(responseCode = "403", description = "Token CSRF ausente o inválido", content = @Content)
    })
    @PostMapping("/registro")
    public ResponseEntity<EntityModel<UsuarioDto>> registrarUsuario(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos de registro del cliente. El rol lo asigna el servidor.",
                    required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Usuario.class),
                            examples = @ExampleObject(name = "Registro de cliente", value = """
                                    {
                                      "email": "cliente@example.com",
                                      "password": "ClaveDemo2027!",
                                      "nombre": "Ana",
                                      "apellido": "Pérez",
                                      "telefono": "+56912345678",
                                      "direccion": "Dirección de ejemplo"
                                    }
                                    """)))
            @RequestBody Usuario usuario) {
        Usuario nuevoUsuario = usuarioService.registrarUsuario(usuario);
        return ResponseEntity.ok(assembler.toRegistroModel(nuevoUsuario));
    }

    // Consultar usuario por ID
    @Operation(summary = "Obtener un usuario por ID",
            description = "Consulta un usuario específico. Acceso exclusivo para administradores.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "400", description = "Identificador con formato inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para administradores", content = @Content),
            @ApiResponse(responseCode = "404", description = "Usuario no encontrado", content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<UsuarioDto>> obtenerUsuarioPorId(
            @Parameter(description = "Identificador del usuario", example = "1")
            @PathVariable Long id) {
        return usuarioService.obtenerUsuarioPorId(id)
                .map(assembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Actualizar datos de usuario
    @Operation(summary = "Actualizar un usuario",
            description = "Actualiza nombre, apellido, teléfono y dirección. "
                    + "No modifica el email, la contraseña ni el rol. Acceso exclusivo para administradores.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Identificador o cuerpo JSON incorrecto", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos o token CSRF inválido", content = @Content)
    })
    @PutMapping("/{id}")
    public ResponseEntity<EntityModel<UsuarioDto>> actualizarUsuario(
            @Parameter(description = "Identificador del usuario que se actualizará", example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Datos personales que se pueden actualizar", required = true,
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = Usuario.class),
                            examples = @ExampleObject(name = "Actualizar datos", value = """
                                    {
                                      "nombre": "Ana",
                                      "apellido": "Pérez",
                                      "telefono": "+56987654321",
                                      "direccion": "Nueva dirección de ejemplo"
                                    }
                                    """)))
            @RequestBody Usuario usuario) {
        Usuario usuarioActualizado = usuarioService.actualizarUsuario(id, usuario);
        return ResponseEntity.ok(assembler.toModel(usuarioActualizado));
    }

    // Eliminar usuario
    @Operation(summary = "Eliminar un usuario",
            description = "Elimina un usuario por su identificador. Acceso exclusivo para administradores.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Operación de eliminación completada", content = @Content),
            @ApiResponse(responseCode = "400", description = "Identificador con formato inválido", content = @Content),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Sin permisos o token CSRF inválido", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarUsuario(
            @Parameter(description = "Identificador del usuario que se eliminará", example = "1")
            @PathVariable Long id) {
        usuarioService.eliminarUsuario(id);
        return ResponseEntity.noContent().build();
    }

    // Listar usuarios
    @Operation(summary = "Listar todos los usuarios",
            description = "Obtiene el listado general de usuarios registrados. Acceso exclusivo para administradores.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente"),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado", content = @Content),
            @ApiResponse(responseCode = "403", description = "Acceso exclusivo para administradores", content = @Content)
    })
    @GetMapping
    public ResponseEntity<RepresentationModel<?>> listarUsuarios() {
        List<Usuario> usuarios = usuarioService.listarUsuarios();
        return ResponseEntity.ok(assembler.toCollectionModel(usuarios,
                linkTo(methodOn(UsuarioController.class).listarUsuarios()).withSelfRel()));
    }
}
