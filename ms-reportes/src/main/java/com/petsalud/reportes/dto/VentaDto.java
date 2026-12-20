package com.petsalud.reportes.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record VentaDto(
        Long id,
        LocalDateTime fecha,
        BigDecimal total,
        Long usuarioId,
        List<Long> productosIds
) {}
