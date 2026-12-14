package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Mascota;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import java.time.LocalDate;

@Relation(itemRelation = "mascota", collectionRelation = "mascotas")
@Schema(description = "Datos de la mascota sin relaciones JPA recursivas")
public record MascotaDto(Long id, String nombre, String especie, String raza,
        LocalDate fechaNacimiento, String sexo, Long propietarioId) {
    public static MascotaDto desde(Mascota mascota) {
        return new MascotaDto(mascota.getId(), mascota.getNombre(), mascota.getEspecie(),
                mascota.getRaza(), mascota.getFechaNacimiento(), mascota.getSexo(),
                mascota.getPropietario() == null ? null : mascota.getPropietario().getId());
    }
}
