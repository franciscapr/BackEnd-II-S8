package com.petsalud.reportes.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record VentasResponse(

        @JsonProperty("_embedded")
        Embedded embedded

) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Embedded(
            List<VentaDto> ventas
    ) {}
}
