package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import java.time.LocalDateTime;

@Relation(itemRelation = "expediente", collectionRelation = "expedientes")
@Schema(description = "Registro clínico sin relaciones JPA recursivas")
public record ExpedienteMedicoDto(Long id, LocalDateTime fecha, String descripcion,
        String diagnostico, String tratamiento, Long mascotaId, Long veterinarioId,
        String vacunaAplicada, String resultadoLaboratorio,
        java.time.LocalDate proximoControl, java.time.LocalDate proximaVacuna,
        java.time.LocalDate proximaDesparasitacion) {
    public static ExpedienteMedicoDto desde(ExpedienteMedico registro) {
        return new ExpedienteMedicoDto(registro.getId(), registro.getFecha(),
                registro.getDescripcion(), registro.getDiagnostico(), registro.getTratamiento(),
                registro.getMascota() == null ? null : registro.getMascota().getId(),
                registro.getVeterinario() == null ? null : registro.getVeterinario().getId(),
                registro.getVacunaAplicada(), registro.getResultadoLaboratorio(),
                registro.getProximoControl(), registro.getProximaVacuna(),
                registro.getProximaDesparasitacion());
    }
}
