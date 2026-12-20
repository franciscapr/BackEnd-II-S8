package com.petsalud.reportes.dto;

import java.math.BigDecimal;
import java.util.List;

public record ReporteComercialDto(

        long cantidadVentas,
        BigDecimal ingresosTotales,
        BigDecimal promedioCompra,
        List<ProductoRanking> productosMasVendidos

) {

    public record ProductoRanking(
            Long productoId,
            Long cantidadVendida
    ) {}
}
