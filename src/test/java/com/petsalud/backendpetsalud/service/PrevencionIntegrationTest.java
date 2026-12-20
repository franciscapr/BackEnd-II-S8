package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;
import jakarta.persistence.EntityManager;
import java.time.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PrevencionIntegrationTest {
    @Autowired EntityManager em;
    @Autowired MockMvc mvc;
    @Autowired PrevencionService prevencion;
    @Autowired CitaService citas;
    @Autowired RecompensaRepository puntos;
    @Autowired NotificacionRepository avisos;
    Usuario propietario, veterinario;
    Mascota mascota;
    LocalDate hoy;

    @BeforeEach
    void preparar() {
        hoy = LocalDate.now(ZoneId.of("America/Santiago"));
        propietario = Usuario.builder().rol(Rol.CLIENTE).email("prev-cliente@example.org")
                .password("test").nombre("Cliente").build();
        veterinario = Usuario.builder().rol(Rol.VETERINARIO).email("prev-vet@example.org")
                .password("test").nombre("Veterinario").build();
        em.persist(propietario);
        em.persist(veterinario);
        mascota = Mascota.builder().nombre("Luna").especie("Gato").propietario(propietario).build();
        em.persist(mascota);
        em.flush();
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void registrarDatosClinicosYFechaPreventiva() throws Exception {
        mvc.perform(post("/api/expedientes").with(csrf())
                .param("mascotaId", mascota.getId().toString())
                .param("veterinarioId", veterinario.getId().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"descripcion":"Control","diagnostico":"Prueba","tratamiento":"Seguimiento",
                     "vacunaAplicada":"Ejemplo","resultadoLaboratorio":"Informe de prueba",
                     "proximaVacuna":"%s"}
                    """.formatted(hoy)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vacunaAplicada").value("Ejemplo"))
                .andExpect(jsonPath("$.resultadoLaboratorio").value("Informe de prueba"))
                .andExpect(jsonPath("$.proximaVacuna").value(hoy.toString()));
    }

    @Test
    void tresAvisosSinCitaNiRepeticiones() {
        em.persist(ExpedienteMedico.builder().mascota(mascota).veterinario(veterinario)
                .proximoControl(hoy).proximaVacuna(hoy.plusDays(1))
                .proximaDesparasitacion(hoy).build());
        em.flush();
        prevencion.revisar();
        em.flush();
        em.clear();
        prevencion.revisar();
        var lista = avisos.findByUsuarioId(propietario.getId());
        assertEquals(3, lista.size());
        assertEquals(3L, lista.stream().map(Notificacion::getMensaje).distinct().count());
        assertTrue(avisos.findByUsuarioId(veterinario.getId()).isEmpty());
    }

    @Test
    void omitirFechasFueraDelPeriodo() {
        em.persist(ExpedienteMedico.builder().mascota(mascota).veterinario(veterinario)
                .proximoControl(hoy.minusDays(3)).proximaVacuna(hoy.plusDays(5)).build());
        em.flush();
        prevencion.revisar();
        assertTrue(avisos.findByUsuarioId(propietario.getId()).isEmpty());
    }

    private Long nuevaCita() {
        Cita cita = Cita.builder().mascota(mascota).veterinario(veterinario)
                .estado("Agendada").fechaHora(LocalDateTime.now().minusHours(1))
                .motivo("Control").build();
        em.persist(cita);
        em.flush();
        return cita.getId();
    }

    @Test
    void otorgarPuntosUnaSolaVezPorServicio() {
        Long id = nuevaCita();
        for (String estado : new String[]{"Atendida", "Completada", "Completada"}) {
            citas.actualizarEstadoCita(id, estado);
            em.flush();
            em.clear();
        }
        var lista = puntos.findByUsuarioId(propietario.getId());
        assertEquals(1, lista.size());
        assertEquals(10, lista.get(0).getPuntos().intValue());
    }

    @Test
    void cancelarNoOtorgaPuntos() {
        citas.actualizarEstadoCita(nuevaCita(), "Cancelada");
        em.flush();
        assertTrue(puntos.findByUsuarioId(propietario.getId()).isEmpty());
    }
}
