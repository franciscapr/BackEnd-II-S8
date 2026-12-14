package com.petsalud.backendpetsalud.assembler;

import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.dto.VentaDto;
import com.petsalud.backendpetsalud.entity.Venta;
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
public class VentaModelAssembler {
    // Se utiliza solamente después de comprobar la autorización en el controlador.
    public EntityModel<VentaDto> toModel(Venta venta, Authentication auth) {
        VentaDto dto = VentaDto.desde(venta);
        EntityModel<VentaDto> modelo = EntityModel.of(dto);
        boolean admin = tieneRol(auth, "ADMIN");
        boolean propietario = tieneRol(auth, "CLIENTE") && venta.getUsuario() != null
                && auth.getName().equals(venta.getUsuario().getEmail());
        if (dto.id() != null) {
            modelo.add(linkTo(methodOn(VentaController.class)
                    .obtenerVentaPorId(dto.id(), null)).withSelfRel());
        }
        if (admin || propietario) {
            modelo.add(linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos"));
            for (Long productoId : dto.productosIds().stream().distinct().toList()) {
                modelo.add(linkTo(methodOn(ProductoController.class)
                        .obtenerProductoPorId(productoId)).withRel("producto"));
            }
            if (dto.usuarioId() != null) {
                modelo.add(linkTo(methodOn(VentaController.class)
                        .listarVentasPorUsuario(dto.usuarioId(), null)).withRel("historial-compras"));
            }
        }
        if (admin) {
            modelo.add(linkTo(methodOn(VentaController.class).listarTodasLasVentas(null)).withRel("ventas"));
            if (dto.usuarioId() != null) {
                modelo.add(linkTo(methodOn(UsuarioController.class)
                        .obtenerUsuarioPorId(dto.usuarioId())).withRel("usuario"));
            }
        }
        return modelo;
    }

    public RepresentationModel<?> toCollectionModel(List<Venta> ventas, Authentication auth, Link self) {
        if (ventas.isEmpty()) {
            return HalModelBuilder.emptyHalModel()
                    .embed(List.of(), LinkRelation.of("ventas"))
                    .link(self).build();
        }
        List<EntityModel<VentaDto>> modelos = ventas.stream().map(v -> toModel(v, auth)).toList();
        return CollectionModel.of(modelos, self)
                .withFallbackType(EntityModel.class, VentaDto.class);
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> rol.equals(a.getAuthority()));
    }
}
