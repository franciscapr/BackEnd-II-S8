package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Venta;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Relation(itemRelation = "venta", collectionRelation = "ventas")
@Schema(description = "Datos de la venta sin relaciones JPA recursivas")
public record VentaDto(Long id, LocalDateTime fecha, BigDecimal total,
                       Long usuarioId, List<Long> productosIds) {
    public static VentaDto desde(Venta venta) {
        List<Long> productosIds = venta.getProductos() == null ? List.of()
                : venta.getProductos().stream().filter(Objects::nonNull)
                    .map(Producto::getId).filter(Objects::nonNull).toList();
        return new VentaDto(venta.getId(), venta.getFecha(), venta.getTotal(),
                venta.getUsuario() == null ? null : venta.getUsuario().getId(), productosIds);
    }
}
