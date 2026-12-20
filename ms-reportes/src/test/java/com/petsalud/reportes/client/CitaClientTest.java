package com.petsalud.reportes.client;

import org.junit.jupiter.api.Test;
import org.springframework.hateoas.MediaTypes;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class CitaClientTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final CitaClient client = new CitaClient(builder, "http://localhost:8080");

    @Test
    void reenviaTokenYLeeColeccionHal() {
        server.expect(requestTo("http://localhost:8080/api/citas"))
                .andExpect(header("Authorization", "Bearer prueba"))
                .andRespond(withSuccess("""
                    {"_embedded":{"citas":[{"id":8,"estado":"Atendida","motivo":"Control"}]}}
                    """, MediaTypes.HAL_JSON));
        assertEquals("Control", client.listar("prueba").get(0).motivo());
        server.verify();
    }

    @Test
    void coleccionVaciaConEnlaceSelf() {
        server.expect(requestTo("http://localhost:8080/api/citas"))
                .andRespond(withSuccess("""
                    {"_links":{"self":{"href":"http://localhost:8080/api/citas"}}}
                    """, MediaTypes.HAL_JSON));
        assertTrue(client.listar("prueba").isEmpty());
        server.verify();
    }
}
