package com.petsalud.backendpetsalud.assembler;

import com.petsalud.backendpetsalud.controller.UsuarioController;
import com.petsalud.backendpetsalud.controller.MascotaController;
import com.petsalud.backendpetsalud.controller.VentaController;
import com.petsalud.backendpetsalud.controller.RecompensaController;
import com.petsalud.backendpetsalud.controller.ProductoController;
import com.petsalud.backendpetsalud.dto.UsuarioDto;
import com.petsalud.backendpetsalud.entity.Usuario;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.LinkRelation;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.mediatype.hal.HalModelBuilder;
import org.springframework.stereotype.Component;
import java.util.List;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class UsuarioModelAssembler {
    // Solo para las operaciones administrativas, protegidas por SecurityConfig.
    public EntityModel<UsuarioDto> toModel(Usuario usuario) {
        UsuarioDto dto = UsuarioDto.desde(usuario);
        EntityModel<UsuarioDto> modelo = EntityModel.of(dto);
        if (dto.id() != null) {
            modelo.add(linkTo(methodOn(UsuarioController.class)
                    .obtenerUsuarioPorId(dto.id())).withSelfRel());
            agregarEnlacesRelacionados(modelo, dto.id());
        }
        modelo.add(linkTo(methodOn(UsuarioController.class).listarUsuarios()).withRel("usuarios"));
        return modelo;
    }

    // El registro es público: no publicar enlaces a operaciones exclusivas del ADMIN.
    // Los recursos relacionados se pueden consultar después de autenticarse como propietario.
    public EntityModel<UsuarioDto> toRegistroModel(Usuario usuario) {
        UsuarioDto dto = UsuarioDto.desde(usuario);
        EntityModel<UsuarioDto> modelo = EntityModel.of(dto);
        if (dto.id() != null) {
            agregarEnlacesRelacionados(modelo, dto.id());
        }
        modelo.add(linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos"));
        return modelo;
    }

    private void agregarEnlacesRelacionados(EntityModel<UsuarioDto> modelo, Long id) {
        modelo.add(linkTo(methodOn(MascotaController.class)
                .listarMascotasPorPropietario(id, null)).withRel("mascotas"));
        modelo.add(linkTo(methodOn(VentaController.class)
                .listarVentasPorUsuario(id, null)).withRel("historial-compras"));
        modelo.add(linkTo(methodOn(RecompensaController.class)
                .listarRecompensasPorUsuario(id, null)).withRel("recompensas"));
    }

    public RepresentationModel<?> toCollectionModel(List<Usuario> usuarios, Link self) {
        if (usuarios.isEmpty()) {
            return HalModelBuilder.emptyHalModel()
                    .embed(List.of(), LinkRelation.of("usuarios"))
                    .link(self).build();
        }
        List<EntityModel<UsuarioDto>> modelos = usuarios.stream().map(this::toModel).toList();
        return CollectionModel.of(modelos, self)
                .withFallbackType(EntityModel.class, UsuarioDto.class);
    }
}
