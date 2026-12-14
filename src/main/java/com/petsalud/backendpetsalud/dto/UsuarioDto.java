package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

@Relation(itemRelation = "usuario", collectionRelation = "usuarios")
@Schema(description = "Datos del usuario sin contraseña ni relaciones JPA recursivas")
public record UsuarioDto(Long id, String email, String nombre, String apellido,
                         String telefono, String direccion, Rol rol) {
    public static UsuarioDto desde(Usuario usuario) {
        return new UsuarioDto(usuario.getId(), usuario.getEmail(), usuario.getNombre(),
                usuario.getApellido(), usuario.getTelefono(), usuario.getDireccion(), usuario.getRol());
    }
}
