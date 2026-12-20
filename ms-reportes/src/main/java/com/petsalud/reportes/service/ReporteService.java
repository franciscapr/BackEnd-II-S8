package com.petsalud.reportes.service;

import com.petsalud.reportes.client.VentaClient;
import com.petsalud.reportes.dto.VentaDto;
import com.petsalud.reportes.dto.ReporteComercialDto;
import com.petsalud.reportes.dto.ReporteComercialDto.ProductoRanking;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReporteService {

    private final VentaClient ventaClient;

    public ReporteService(VentaClient ventaClient) {
        this.ventaClient = ventaClient;
    }

    public ReporteComercialDto generarReporte(String token) {

        List<VentaDto> ventas =
                ventaClient.obtenerVentas(token);

        // Calcular ingresos totales
        BigDecimal ingresos = ventas.stream()
                .map(VentaDto::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calcular promedio de compra
        BigDecimal promedio = ventas.isEmpty()
                ? BigDecimal.ZERO
                : ingresos.divide(
                        BigDecimal.valueOf(ventas.size()),
                        2,
                        RoundingMode.HALF_UP);

        // Contabilizar productos vendidos
        Map<Long, Long> cantidades = ventas.stream()
                .flatMap(venta -> venta.productosIds().stream())
                .collect(Collectors.groupingBy(
                        id -> id,
                        Collectors.counting()));

        // Ordenar productos por cantidad vendida
        List<ProductoRanking> ranking = cantidades.entrySet()
                .stream()
                .map(entry -> new ProductoRanking(
                        entry.getKey(),
                        entry.getValue()))
                .sorted(Comparator
                        .comparing(ProductoRanking::cantidadVendida)
                        .reversed()
                        .thenComparing(ProductoRanking::productoId))
                .toList();

        return new ReporteComercialDto(
                ventas.size(),
                ingresos,
                promedio,
                ranking
        );
    }
}
