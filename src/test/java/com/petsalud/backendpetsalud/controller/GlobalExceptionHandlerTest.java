package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.assembler.CitaModelAssembler;
import com.petsalud.backendpetsalud.exception.GlobalExceptionHandler;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import com.petsalud.backendpetsalud.service.CitaService;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CitaController.class)
@Import({SecurityConfig.class, CitaModelAssembler.class, GlobalExceptionHandler.class})
class GlobalExceptionHandlerTest {

    @Autowired private MockMvc mvc;
    @MockBean private CitaService citaService;
    @MockBean private MascotaService mascotaService;
    @MockBean private UsuarioService usuarioService;
    @MockBean private UsuarioDetailsService usuarioDetailsService;

    private final LocalDateTime fecha = LocalDateTime.now().plusDays(7).withNano(0);

    private MockHttpServletRequestBuilder solicitud() {
        return post("/api/citas")
                .with(csrf())
                .accept(MediaTypes.HAL_JSON)
                .param("mascotaId", "1")
                .param("veterinarioId", "2")
                .param("fechaHora", fecha.toString())
                .param("motivo", "Control preventivo");
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void veterinarioInvalidoDevuelve400SinTraza() throws Exception {
        when(citaService.agendarCita(1L, 2L, fecha, "Control preventivo"))
                .thenThrow(new IllegalArgumentException("El usuario seleccionado no es veterinario"));

        mvc.perform(solicitud())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El usuario seleccionado no es veterinario"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void errorInternoNoExponeDetalles() throws Exception {
        when(citaService.agendarCita(1L, 2L, fecha, "Control preventivo"))
                .thenThrow(new IllegalArgumentException("Detalle interno de prueba"));

        mvc.perform(solicitud())
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Ocurrió un error interno en la API"))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void mantieneAutenticacionObligatoria() throws Exception {
        mvc.perform(solicitud()).andExpect(status().isUnauthorized());
        verifyNoInteractions(citaService);
    }
}
