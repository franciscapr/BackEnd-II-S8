package com.petsalud.backendpetsalud.assembler;

import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.dto.CitaDto;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Usuario;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class CitaModelAssembler {

    private static final Set<String> ESTADOS_CON_ACCESO_CLINICO =
            Set.of("Agendada", "Confirmada", "Atendida", "Completada");

    public EntityModel<CitaDto> toModel(Cita cita, Authentication auth) {
        CitaDto dto = CitaDto.desde(cita);
        EntityModel<CitaDto> modelo = EntityModel.of(dto);

        boolean admin = tieneRol(auth, "ADMIN");
        boolean propietario = tieneRol(auth, "CLIENTE") && cita.getMascota() != null
                && corresponde(cita.getMascota().getPropietario(), auth);
        boolean veterinario = tieneRol(auth, "VETERINARIO")
                && corresponde(cita.getVeterinario(), auth);

        if (dto.id() != null) {
            modelo.add(linkTo(methodOn(CitaController.class)
                    .obtenerCitaPorId(dto.id(), null)).withSelfRel());
        }
        if (admin) {
            modelo.add(linkTo(methodOn(CitaController.class)
                    .listarTodasLasCitas(null)).withRel("citas"));
        }
        if (dto.mascotaId() != null && (admin || propietario)) {
            modelo.add(linkTo(methodOn(MascotaController.class)
                    .obtenerMascotaPorId(dto.mascotaId(), null)).withRel("mascota"));
            modelo.add(linkTo(methodOn(CitaController.class)
                    .listarCitasPorMascota(dto.mascotaId(), null)).withRel("citas-mascota"));
        }
        if (dto.mascotaId() != null && (admin || (veterinario
                && cita.getEstado() != null && ESTADOS_CON_ACCESO_CLINICO.contains(cita.getEstado())))) {
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class)
                    .listarRegistrosPorMascota(dto.mascotaId(), null)).withRel("expedientes"));
        }
        if (dto.veterinarioId() != null && (admin || veterinario)) {
            modelo.add(linkTo(methodOn(CitaController.class)
                    .listarCitasPorVeterinario(dto.veterinarioId(), null)).withRel("agenda-veterinaria"));
        }
        return modelo;
    }

    public CollectionModel<EntityModel<CitaDto>> toCollectionModel(
            List<Cita> citas, Authentication auth, Link self) {
        List<EntityModel<CitaDto>> modelos = citas.stream()
                .map(cita -> toModel(cita, auth)).toList();
        return CollectionModel.of(modelos, self)
                .withFallbackType(EntityModel.class, CitaDto.class);
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> rol.equals(a.getAuthority()));
    }

    private boolean corresponde(Usuario usuario, Authentication auth) {
        return auth != null && usuario != null && usuario.getEmail() != null
                && usuario.getEmail().equals(auth.getName());
    }
}
