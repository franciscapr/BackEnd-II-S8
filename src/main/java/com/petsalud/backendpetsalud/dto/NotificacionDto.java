package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Notificacion;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import java.time.LocalDateTime;

@Relation(itemRelation = "notificacion", collectionRelation = "notificaciones")
@Schema(description = "Notificación sin relaciones JPA recursivas")
public record NotificacionDto(Long id, String mensaje, String tipo,
                              LocalDateTime fecha, Boolean leida, Long usuarioId) {
    public static NotificacionDto desde(Notificacion n) {
        return new NotificacionDto(n.getId(), n.getMensaje(), n.getTipo(),
                n.getFecha(), n.getLeida(),
                n.getUsuario() == null ? null : n.getUsuario().getId());
    }
}
