package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.assembler.MascotaModelAssembler;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import com.petsalud.backendpetsalud.service.MascotaService;
import com.petsalud.backendpetsalud.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.hateoas.MediaTypes;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MascotaController.class)
@Import({SecurityConfig.class, MascotaModelAssembler.class})
class MascotaHateoasTest {
    @Autowired private MockMvc mvc;
    @MockBean private MascotaService mascotaService;
    @MockBean private UsuarioService usuarioService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;

    private Mascota mascota() {
        return Mascota.builder().id(3L).nombre("Luna")
                .propietario(Usuario.builder().id(1L).email("ana@petsalud.cl").build()).build();
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void administradorRecibeEnlacesRelacionados() throws Exception {
        when(mascotaService.obtenerMascotaPorId(3L)).thenReturn(Optional.of(mascota()));
        mvc.perform(get("/api/mascotas/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Luna"))
                .andExpect(jsonPath("$.propietarioId").value(1))
                .andExpect(jsonPath("$.propietario").doesNotExist())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/mascotas/3"))
                .andExpect(jsonPath("$._links.citas.href").value("http://localhost/api/citas/mascota/3"))
                .andExpect(jsonPath("$._links.expedientes.href").value("http://localhost/api/expedientes/mascota/3"))
                .andExpect(jsonPath("$._links.propietario.href").value("http://localhost/api/usuarios/1"));
    }

    @Test @WithMockUser(username = "ana@petsalud.cl", authorities = "CLIENTE")
    void propietarioRecibeSoloEnlacesPermitidos() throws Exception {
        when(mascotaService.obtenerMascotaPorId(3L)).thenReturn(Optional.of(mascota()));
        mvc.perform(get("/api/mascotas/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.citas.href").exists())
                .andExpect(jsonPath("$._links['mascotas-propietario'].href").exists())
                .andExpect(jsonPath("$._links.expedientes").doesNotExist())
                .andExpect(jsonPath("$._links.propietario").doesNotExist());
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void listadoIncluyeColeccionYEnlaceSelf() throws Exception {
        when(mascotaService.listarMascotasPorPropietario(1L)).thenReturn(List.of(mascota()));
        mvc.perform(get("/api/mascotas/propietario/1").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.mascotas[0].id").value(3))
                .andExpect(jsonPath("$._embedded.mascotas[0]._links.self.href").exists())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/mascotas/propietario/1"));
    }

    @Test @WithMockUser(authorities = "ADMIN")
    void listadoVacioConservaColeccion() throws Exception {
        when(mascotaService.listarMascotasPorPropietario(99L)).thenReturn(List.of());
        mvc.perform(get("/api/mascotas/propietario/99").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.mascotas.length()").value(0))
                .andExpect(jsonPath("$._links.self.href").exists());
    }

    @Test @WithMockUser(username = "otro@petsalud.cl", authorities = "CLIENTE")
    void clienteNoPuedeConsultarMascotaAjena() throws Exception {
        when(mascotaService.obtenerMascotaPorId(3L)).thenReturn(Optional.of(mascota()));
        mvc.perform(get("/api/mascotas/3").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isForbidden());
    }
}
