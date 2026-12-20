package com.petsalud.reportes.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.hateoas.MediaTypes;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class CitaClient {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Cita(String estado, String motivo) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Contenido(List<Cita> citas) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Respuesta(@JsonProperty("_embedded") Contenido contenido,
                            @JsonProperty("_links") java.util.Map<String, Object> links) {}

    private final RestClient http;

    public CitaClient(RestClient.Builder builder, @Value("${petsalud.api.url}") String url) {
        http = builder.baseUrl(url).build();
    }

    public List<Cita> listar(String token) {
        Respuesta r = http.get().uri("/api/citas")
                .headers(h -> h.setBearerAuth(token))
                .accept(MediaTypes.HAL_JSON).retrieve().body(Respuesta.class);
        // Una colección HAL vacía puede tener únicamente el enlace self.
        if (r != null && r.contenido() == null && r.links() != null
                && r.links().containsKey("self")) return List.of();
        if (r == null || r.contenido() == null || r.contenido().citas() == null) {
            throw new IllegalStateException("Respuesta de citas invalida");
        }
        return r.contenido().citas();
    }
}
