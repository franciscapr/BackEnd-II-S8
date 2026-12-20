package com.petsalud.reportes.client;

import com.petsalud.reportes.dto.VentaDto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class VentaClientTest {

    private MockRestServiceServer server;
    private VentaClient ventaClient;

    private static final String BASE_URL =
            "http://localhost:8080";

    private static final String URL =
            BASE_URL + "/api/ventas";

    private static final MediaType HAL_JSON =
            MediaType.parseMediaType("application/hal+json");

    @BeforeEach
    void configurar() {

        RestClient.Builder builder = RestClient.builder();

        server = MockRestServiceServer
                .bindTo(builder)
                .build();

        ventaClient = new VentaClient(builder, BASE_URL);
    }

    @Test
    @DisplayName("INT01 - Obtener ventas mediante HTTP")
    void obtenerVentasCorrectamente() {

        String respuesta = """
            {
                "_embedded": {
                    "ventas": [
                        {
                            "id": 1,
                            "fecha": "2026-12-20T10:00:00",
                            "total": 15000,
                            "usuarioId": 1,
                            "productosIds": [1,2],
                            "_links": {
                                "self": {
                                    "href": "http://localhost:8080/api/ventas/1"
                                }
                            }
                        }
                    ]
                }
            }
            """;

        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(respuesta, HAL_JSON));

        List<VentaDto> ventas =
                ventaClient.obtenerVentas("token");

        assertEquals(1, ventas.size());
        assertEquals(Long.valueOf(1L), ventas.get(0).id());

        assertEquals(0,
                new BigDecimal("15000")
                        .compareTo(ventas.get(0).total()));

        assertEquals(List.of(1L, 2L),
                ventas.get(0).productosIds());

        server.verify();
    }

    @Test
    @DisplayName("INT02 - Interpretar ventas vacias")
    void obtenerVentasVacias() {

        String respuesta = """
            {
                "_embedded": {
                    "ventas": []
                }
            }
            """;

        server.expect(requestTo(URL))
                .andRespond(withSuccess(respuesta, HAL_JSON));

        List<VentaDto> ventas =
                ventaClient.obtenerVentas("token");

        assertTrue(ventas.isEmpty());

        server.verify();
    }

    @Test
    @DisplayName("INT03 - Verificar envio del token JWT")
    void verificarEnvioToken() {

        String respuesta = """
            {
                "_embedded": {
                    "ventas": []
                }
            }
            """;

        server.expect(requestTo(URL))
                .andExpect(header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer token-prueba"))
                .andRespond(withSuccess(respuesta, HAL_JSON));

        ventaClient.obtenerVentas("token-prueba");

        server.verify();
    }

    @Test
    @DisplayName("INT04 - Respuesta HTTP 401")
    void errorNoAutorizado() {

        server.expect(requestTo(URL))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThrows(
                HttpClientErrorException.Unauthorized.class,
                () -> ventaClient.obtenerVentas("token"));

        server.verify();
    }

    @Test
    @DisplayName("INT05 - Respuesta HTTP 403")
    void errorAccesoDenegado() {

        server.expect(requestTo(URL))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThrows(
                HttpClientErrorException.Forbidden.class,
                () -> ventaClient.obtenerVentas("token"));

        server.verify();
    }

    @Test
    @DisplayName("INT06 - Error interno del backend principal")
    void errorServidor() {

        server.expect(requestTo(URL))
                .andRespond(withServerError());

        assertThrows(
                HttpServerErrorException.class,
                () -> ventaClient.obtenerVentas("token"));

        server.verify();
    }

    @Test
    @DisplayName("INT07 - Detectar respuesta invalida")
    void respuestaInvalida() {

        server.expect(requestTo(URL))
                .andRespond(withSuccess("{}", HAL_JSON));

        assertThrows(
                IllegalStateException.class,
                () -> ventaClient.obtenerVentas("token"));

        server.verify();
    }
}
