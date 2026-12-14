package com.petsalud.backendpetsalud.assembler;

import com.petsalud.backendpetsalud.controller.NotificacionController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.dto.NotificacionDto;
import com.petsalud.backendpetsalud.entity.Notificacion;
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
public class NotificacionModelAssembler {
    // El controlador valida el acceso antes de construir los enlaces.
    public EntityModel<NotificacionDto> toModel(Notificacion n, Authentication auth) {
        NotificacionDto dto = NotificacionDto.desde(n);
        EntityModel<NotificacionDto> modelo = EntityModel.of(dto);
        boolean admin = auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> "ADMIN".equals(a.getAuthority()));
        boolean propietario = auth != null && auth.isAuthenticated()
                && n.getUsuario() != null && auth.getName().equals(n.getUsuario().getEmail());
        if (dto.id() != null) {
            modelo.add(linkTo(methodOn(NotificacionController.class)
                    .obtenerNotificacionPorId(dto.id(), null)).withSelfRel());
            if ((admin || propietario) && Boolean.FALSE.equals(dto.leida())) {
                modelo.add(linkTo(methodOn(NotificacionController.class)
                        .marcarComoLeida(dto.id(), null)).withRel("marcar-leida"));
            }
        }
        if (dto.usuarioId() != null && (admin || propietario)) {
            modelo.add(linkTo(methodOn(NotificacionController.class)
                    .listarNotificacionesPorUsuario(dto.usuarioId(), null)).withRel("notificaciones-usuario"));
            modelo.add(linkTo(methodOn(NotificacionController.class)
                    .listarNotificacionesNoLeidas(dto.usuarioId(), null)).withRel("no-leidas"));
        }
        if (admin && dto.usuarioId() != null) {
            modelo.add(linkTo(methodOn(UsuarioController.class)
                    .obtenerUsuarioPorId(dto.usuarioId())).withRel("usuario"));
        }
        return modelo;
    }

    public RepresentationModel<?> toCollectionModel(List<Notificacion> notificaciones,
                                                      Authentication auth, Link self) {
        if (notificaciones.isEmpty()) {
            return HalModelBuilder.emptyHalModel()
                    .embed(List.of(), LinkRelation.of("notificaciones"))
                    .link(self).build();
        }
        List<EntityModel<NotificacionDto>> modelos = notificaciones.stream()
                .map(n -> toModel(n, auth)).toList();
        return CollectionModel.of(modelos, self)
                .withFallbackType(EntityModel.class, NotificacionDto.class);
    }
}
