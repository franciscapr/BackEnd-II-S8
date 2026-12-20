package com.petsalud.reportes.service;

import com.petsalud.reportes.client.VentaClient;
import com.petsalud.reportes.dto.VentaDto;
import com.petsalud.reportes.dto.ReporteComercialDto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock
    private VentaClient ventaClient;

    @InjectMocks
    private ReporteService reporteService;

    // Datos simulados para las pruebas
    private List<VentaDto> crearVentas() {

        VentaDto venta1 = new VentaDto(
                1L,
                LocalDateTime.of(2026, 12, 1, 10, 0),
                new BigDecimal("15000"),
                1L,
                List.of(1L, 2L)
        );

        VentaDto venta2 = new VentaDto(
                2L,
                LocalDateTime.of(2026, 12, 2, 11, 0),
                new BigDecimal("25000"),
                2L,
                List.of(2L, 3L)
        );

        VentaDto venta3 = new VentaDto(
                3L,
                LocalDateTime.of(2026, 12, 3, 12, 0),
                new BigDecimal("20000"),
                3L,
                List.of(2L, 4L)
        );

        return List.of(venta1, venta2, venta3);
    }

    @Test
    @DisplayName("REP01 - Calcular ingresos totales")
    void calcularIngresosTotales() {

        when(ventaClient.obtenerVentas("token"))
                .thenReturn(crearVentas());

        ReporteComercialDto reporte =
                reporteService.generarReporte("token");

        assertEquals(3L, reporte.cantidadVentas());

        assertEquals(0,
                new BigDecimal("60000")
                        .compareTo(reporte.ingresosTotales()));
    }

    @Test
    @DisplayName("REP02 - Calcular promedio de compra")
    void calcularPromedioCompra() {

        when(ventaClient.obtenerVentas("token"))
                .thenReturn(crearVentas());

        ReporteComercialDto reporte =
                reporteService.generarReporte("token");

        assertEquals(0,
                new BigDecimal("20000.00")
                        .compareTo(reporte.promedioCompra()));
    }

    @Test
    @DisplayName("REP03 - Identificar producto mas vendido")
    void identificarProductoMasVendido() {

        when(ventaClient.obtenerVentas("token"))
                .thenReturn(crearVentas());

        ReporteComercialDto reporte =
                reporteService.generarReporte("token");

        assertEquals(4,
                reporte.productosMasVendidos().size());

        assertEquals(Long.valueOf(2L),
                reporte.productosMasVendidos()
                        .get(0).productoId());

        assertEquals(Long.valueOf(3L),
                reporte.productosMasVendidos()
                        .get(0).cantidadVendida());
    }

    @Test
    @DisplayName("REP04 - Reporte sin ventas registradas")
    void generarReporteSinVentas() {

        when(ventaClient.obtenerVentas("token"))
                .thenReturn(List.of());

        ReporteComercialDto reporte =
                reporteService.generarReporte("token");

        assertEquals(0L, reporte.cantidadVentas());

        assertEquals(BigDecimal.ZERO,
                reporte.ingresosTotales());

        assertEquals(BigDecimal.ZERO,
                reporte.promedioCompra());

        assertTrue(
                reporte.productosMasVendidos().isEmpty());
    }

    @Test
    @DisplayName("REP05 - Verificar llamada al cliente REST")
    void verificarComunicacionConCliente() {

        when(ventaClient.obtenerVentas("token"))
                .thenReturn(crearVentas());

        reporteService.generarReporte("token");

        verify(ventaClient, times(1))
                .obtenerVentas("token");

        verifyNoMoreInteractions(ventaClient);
    }

    @Test
    @DisplayName("REP06 - Propagar error de comunicacion")
    void manejarErrorComunicacion() {

        when(ventaClient.obtenerVentas("token"))
                .thenThrow(new IllegalStateException(
                        "Servicio de ventas no disponible"));

        IllegalStateException error =
                assertThrows(IllegalStateException.class,
                        () -> reporteService.generarReporte("token"));

        assertEquals(
                "Servicio de ventas no disponible",
                error.getMessage());
    }
}
