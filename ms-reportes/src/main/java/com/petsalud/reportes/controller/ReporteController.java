package com.petsalud.reportes.controller;

import com.petsalud.reportes.service.TendenciasService;
import com.petsalud.reportes.dto.ReporteComercialDto;
import com.petsalud.reportes.service.ReporteService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.*;

@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP,
        scheme = "bearer", bearerFormat = "JWT")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/reportes")
@Tag(name = "Reportes comerciales",
     description = "Indicadores comerciales de PETSALUD")
public class ReporteController {

    private final ReporteService reporteService;

    private final TendenciasService tendencias;

    public ReporteController(ReporteService reporteService, TendenciasService tendencias) {
        this.tendencias = tendencias;
        this.reporteService = reporteService;
    }

    @Operation(
        summary = "Obtener reporte comercial",
        description = "Calcula ingresos, promedio de compra y productos mas vendidos"
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Reporte generado"),
        @ApiResponse(responseCode = "401", description = "Token invalido"),
        @ApiResponse(responseCode = "403", description = "Acceso denegado")
    })
    @GetMapping(
        value = "/comercial",
        produces = MediaTypes.HAL_JSON_VALUE
    )
    public ResponseEntity<EntityModel<ReporteComercialDto>>
            obtenerReporteComercial(@AuthenticationPrincipal Jwt jwt) {

        ReporteComercialDto reporte =
                reporteService.generarReporte(jwt.getTokenValue());

        EntityModel<ReporteComercialDto> modelo =
                EntityModel.of(reporte);

        modelo.add(
                linkTo(methodOn(ReporteController.class)
                        .obtenerReporteComercial(null))
                        .withSelfRel()
        );

        modelo.add(linkTo(methodOn(ReporteController.class).obtenerTendencias(null))
                .withRel("tendencias"));
        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Tendencias mensuales y demanda de servicios",
            description = "Meses con ventas y categorías inferidas de citas no canceladas. "
                    + "Cada cita cuenta una vez, incluso si sigue agendada.")
    @GetMapping(value = "/tendencias", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<EntityModel<TendenciasService.Resumen>> obtenerTendencias(
            @AuthenticationPrincipal Jwt jwt) {
        var modelo = EntityModel.of(tendencias.generar(jwt.getTokenValue()));
        modelo.add(linkTo(methodOn(ReporteController.class).obtenerTendencias(null)).withSelfRel());
        modelo.add(linkTo(methodOn(ReporteController.class).obtenerReporteComercial(null))
                .withRel("comercial"));
        return ResponseEntity.ok(modelo);
    }
}
