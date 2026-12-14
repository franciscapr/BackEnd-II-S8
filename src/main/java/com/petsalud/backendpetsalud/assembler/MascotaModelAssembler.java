package com.petsalud.backendpetsalud.assembler;

import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.CitaController;
import com.petsalud.backendpetsalud.controller.ExpedienteMedicoController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.dto.MascotaDto;
import com.petsalud.backendpetsalud.entity.Mascota;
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
public class MascotaModelAssembler {
    // Se invoca después de comprobar los permisos en el controlador.
    public EntityModel<MascotaDto> toModel(Mascota mascota, Authentication auth) {
        MascotaDto dto = MascotaDto.desde(mascota);
        EntityModel<MascotaDto> modelo = EntityModel.of(dto);
        boolean admin = tieneRol(auth, "ADMIN");
        boolean propietario = tieneRol(auth, "CLIENTE") && mascota.getPropietario() != null
                && auth.getName().equals(mascota.getPropietario().getEmail());

        if (dto.id() != null) {
            modelo.add(linkTo(methodOn(MascotaController.class)
                    .obtenerMascotaPorId(dto.id(), null)).withSelfRel());
            if (admin || propietario) {
                modelo.add(linkTo(methodOn(CitaController.class)
                        .listarCitasPorMascota(dto.id(), null)).withRel("citas"));
            }
            if (admin) {
                modelo.add(linkTo(methodOn(ExpedienteMedicoController.class)
                        .listarRegistrosPorMascota(dto.id(), null)).withRel("expedientes"));
            }
        }
        if (dto.propietarioId() != null && (admin || propietario)) {
            modelo.add(linkTo(methodOn(MascotaController.class)
                    .listarMascotasPorPropietario(dto.propietarioId(), null)).withRel("mascotas-propietario"));
        }
        if (dto.propietarioId() != null && admin) {
            modelo.add(linkTo(methodOn(UsuarioController.class)
                    .obtenerUsuarioPorId(dto.propietarioId())).withRel("propietario"));
        }
        return modelo;
    }

    public RepresentationModel<?> toCollectionModel(List<Mascota> mascotas,
            Authentication auth, Link self) {
        if (mascotas.isEmpty()) {
            return HalModelBuilder.emptyHalModel()
                    .embed(List.of(), LinkRelation.of("mascotas"))
                    .link(self).build();
        }
        List<EntityModel<MascotaDto>> modelos = mascotas.stream()
                .map(mascota -> toModel(mascota, auth)).toList();
        return CollectionModel.of(modelos, self)
                .withFallbackType(EntityModel.class, MascotaDto.class);
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> rol.equals(a.getAuthority()));
    }
}
