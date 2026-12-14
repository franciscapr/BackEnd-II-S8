package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Recompensa;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import java.time.LocalDateTime;

@Relation(itemRelation = "recompensa", collectionRelation = "recompensas")
@Schema(description = "Datos de recompensa sin relaciones JPA recursivas")
public record RecompensaDto(Long id, Integer puntos, String descripcion,
                            LocalDateTime fecha, Long usuarioId) {
    public static RecompensaDto desde(Recompensa recompensa) {
        return new RecompensaDto(recompensa.getId(), recompensa.getPuntos(),
                recompensa.getDescripcion(), recompensa.getFecha(),
                recompensa.getUsuario() == null ? null : recompensa.getUsuario().getId());
    }
}
