package com.petsalud.backendpetsalud.assembler;

import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.dto.ExpedienteMedicoDto;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.LinkRelation;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.mediatype.hal.HalModelBuilder;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import java.util.List;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class ExpedienteMedicoModelAssembler {
    // Invocado únicamente después de las verificaciones de acceso del controlador.
    public EntityModel<ExpedienteMedicoDto> toModel(ExpedienteMedico registro, Authentication auth) {
        ExpedienteMedicoDto dto = ExpedienteMedicoDto.desde(registro);
        EntityModel<ExpedienteMedicoDto> modelo = EntityModel.of(dto);
        boolean admin = tieneRol(auth, "ADMIN");
        boolean veterinario = tieneRol(auth, "VETERINARIO");
        if (dto.id() != null) {
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class)
                    .obtenerRegistroPorId(dto.id(), null)).withSelfRel());
        }
        if (dto.mascotaId() != null && (admin || veterinario)) {
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class)
                    .listarRegistrosPorMascota(dto.mascotaId(), null)).withRel("historial-clinico"));
        }
        if (admin) {
            modelo.add(linkTo(methodOn(ExpedienteMedicoController.class)
                    .listarTodosLosExpedientes(null)).withRel("expedientes"));
            if (dto.mascotaId() != null) {
                modelo.add(linkTo(methodOn(MascotaController.class)
                        .obtenerMascotaPorId(dto.mascotaId(), null)).withRel("mascota"));
                modelo.add(linkTo(methodOn(CitaController.class)
                        .listarCitasPorMascota(dto.mascotaId(), null)).withRel("citas-mascota"));
            }
        }
        return modelo;
    }

    public RepresentationModel<?> toCollectionModel(
            List<ExpedienteMedico> registros, Authentication auth, Link self) {
        // HAL no garantiza _embedded para CollectionModel sin elementos.
        // Construir explícitamente la colección vacía y conservar su enlace self.
        if (registros.isEmpty()) {
            return HalModelBuilder.emptyHalModel()
                    .embed(List.of(), LinkRelation.of("expedientes"))
                    .link(self)
                    .build();
        }
        List<EntityModel<ExpedienteMedicoDto>> modelos = registros.stream()
                .map(registro -> toModel(registro, auth)).toList();
        return CollectionModel.of(modelos, self)
                .withFallbackType(EntityModel.class, ExpedienteMedicoDto.class);
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> rol.equals(a.getAuthority()));
    }
}
