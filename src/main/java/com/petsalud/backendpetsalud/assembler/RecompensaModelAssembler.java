package com.petsalud.backendpetsalud.assembler;

import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.dto.RecompensaDto;
import com.petsalud.backendpetsalud.entity.Recompensa;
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
public class RecompensaModelAssembler {
    // El controlador comprueba los permisos antes de construir el modelo.
    public EntityModel<RecompensaDto> toModel(Recompensa recompensa, Authentication auth) {
        RecompensaDto dto = RecompensaDto.desde(recompensa);
        EntityModel<RecompensaDto> modelo = EntityModel.of(dto);
        boolean admin = auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> "ADMIN".equals(a.getAuthority()));
        boolean propietario = auth != null && auth.isAuthenticated()
                && recompensa.getUsuario() != null
                && auth.getName().equals(recompensa.getUsuario().getEmail());
        if (dto.id() != null) {
            modelo.add(linkTo(methodOn(RecompensaController.class)
                    .obtenerRecompensaPorId(dto.id(), null)).withSelfRel());
        }
        if (dto.usuarioId() != null && (admin || propietario)) {
            modelo.add(linkTo(methodOn(RecompensaController.class)
                    .listarRecompensasPorUsuario(dto.usuarioId(), null)).withRel("recompensas-usuario"));
        }
        if (admin && dto.usuarioId() != null) {
            modelo.add(linkTo(methodOn(UsuarioController.class)
                    .obtenerUsuarioPorId(dto.usuarioId())).withRel("usuario"));
        }
        return modelo;
    }

    public RepresentationModel<?> toCollectionModel(List<Recompensa> recompensas, Authentication auth, Link self) {
        if (recompensas.isEmpty()) {
            return HalModelBuilder.emptyHalModel()
                    .embed(List.of(), LinkRelation.of("recompensas"))
                    .link(self).build();
        }
        List<EntityModel<RecompensaDto>> modelos = recompensas.stream()
                .map(r -> toModel(r, auth)).toList();
        return CollectionModel.of(modelos, self)
                .withFallbackType(EntityModel.class, RecompensaDto.class);
    }
}
