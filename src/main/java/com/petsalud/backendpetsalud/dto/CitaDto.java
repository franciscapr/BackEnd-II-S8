package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Cita;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import java.time.LocalDateTime;

/** Representación de salida sin relaciones JPA recursivas. */
@Relation(itemRelation = "cita", collectionRelation = "citas")
@Schema(description = "Datos de una cita médica y los identificadores de sus recursos asociados")
public record CitaDto(
        Long id,
        LocalDateTime fechaHora,
        String estado,
        String motivo,
        Long mascotaId,
        Long veterinarioId) {

    public static CitaDto desde(Cita cita) {
        return new CitaDto(cita.getId(), cita.getFechaHora(),
                cita.getEstado(), cita.getMotivo(),
                cita.getMascota() == null ? null : cita.getMascota().getId(),
                cita.getVeterinario() == null ? null : cita.getVeterinario().getId());
    }
}
