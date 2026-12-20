package com.petsalud.reportes.client;

import com.petsalud.reportes.dto.VentaDto;
import com.petsalud.reportes.dto.VentasResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class VentaClient {

    private final RestClient restClient;

    public VentaClient(
            RestClient.Builder builder,
            @Value("${petsalud.api.url}") String baseUrl) {

        this.restClient = builder
                .baseUrl(baseUrl)
                .build();
    }

    // Comunicacion HTTP con el backend principal
    public List<VentaDto> obtenerVentas(String token) {

        VentasResponse respuesta = restClient.get()
                .uri("/api/ventas")
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + token)
                .accept(MediaTypes.HAL_JSON)
                .retrieve()
                .body(VentasResponse.class);

        if (respuesta == null ||
                respuesta.embedded() == null ||
                respuesta.embedded().ventas() == null) {

            throw new IllegalStateException(
                    "Respuesta de ventas invalida");
        }

        return respuesta.embedded().ventas();
    }
}
