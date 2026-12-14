package com.petsalud.backendpetsalud.assembler;

import com.petsalud.backendpetsalud.entity.Producto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProductoModelAssemblerTest {

    private final ProductoModelAssembler assembler = new ProductoModelAssembler();

    @BeforeEach
    void configurarSolicitud() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void limpiarSolicitud() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void incluyeEnlacesAlProductoCatalogoYCategoria() {
        Producto producto = Producto.builder().id(1L)
                .nombre("Alimento").categoria("Alimentacion").build();

        EntityModel<Producto> modelo = assembler.toModel(producto);

        assertSame(producto, modelo.getContent());
        assertTrue(modelo.getRequiredLink("self").getHref().endsWith("/api/productos/1"));
        assertTrue(modelo.getRequiredLink("productos").getHref().endsWith("/api/productos"));
        assertTrue(modelo.getRequiredLink("categoria").getHref()
                .endsWith("/api/productos/categoria?categoria=Alimentacion"));
    }

    @Test
    void coleccionVaciaConservaEnlaceAlCatalogo() {
        CollectionModel<EntityModel<Producto>> modelo = assembler.toCollectionModel(List.of());
        assertTrue(modelo.getContent().isEmpty());
        assertTrue(modelo.getRequiredLink("productos").getHref().endsWith("/api/productos"));
    }

    @Test
    void coleccionIncluyeEnlaceIndividual() {
        Producto producto = Producto.builder().id(2L).nombre("Juguete").build();
        CollectionModel<EntityModel<Producto>> modelo = assembler.toCollectionModel(List.of(producto));
        assertEquals(1, modelo.getContent().size());
        assertTrue(modelo.getContent().iterator().next().getRequiredLink("self")
                .getHref().endsWith("/api/productos/2"));
    }
}
