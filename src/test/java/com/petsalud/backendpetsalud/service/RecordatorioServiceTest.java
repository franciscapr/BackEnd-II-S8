package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecordatorioServiceTest {

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private NotificacionRepository notificacionRepository;

    @Mock
    private NotificacionService notificacionService;

    @InjectMocks
    private RecordatorioService recordatorioService;

    private Cita crearCita(Long id, String estado) {

        Usuario propietario = new Usuario();
        propietario.setId(1L);
        propietario.setNombre("Ana");

        Mascota mascota = new Mascota();
        mascota.setId(1L);
        mascota.setNombre("Firulais");
        mascota.setPropietario(propietario);

        Cita cita = new Cita();
        cita.setId(id);
        cita.setEstado(estado);
        cita.setFechaHora(LocalDateTime.now().plusHours(12));
        cita.setMascota(mascota);
        cita.setMotivo("Vacunacion");

        return cita;
    }

    @ParameterizedTest
    @ValueSource(strings = {"Agendada", "Confirmada"})
    @DisplayName("Generar recordatorios para citas activas")
    void generarRecordatorioCitaActiva(String estado) {

        Cita cita = crearCita(1L, estado);

        when(citaRepository.findByFechaHoraBetween(any(), any()))
                .thenReturn(List.of(cita));

        recordatorioService.generarRecordatorios();

        verify(notificacionService).enviarNotificacion(
                eq(1L),
                argThat(n ->
                        "Recordatorio".equals(n.getTipo())
                        && n.getMensaje().contains("Firulais")
                        && n.getMensaje().contains("Nro. 1")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Cancelada", "Atendida", "Completada"})
    @DisplayName("Omitir citas inactivas")
    void omitirCitasInactivas(String estado) {

        Cita cita = crearCita(1L, estado);

        when(citaRepository.findByFechaHoraBetween(any(), any()))
                .thenReturn(List.of(cita));

        recordatorioService.generarRecordatorios();

        verifyNoInteractions(notificacionService);
    }

    @Test
    @DisplayName("Evitar recordatorios duplicados")
    void evitarDuplicados() {

        Cita cita = crearCita(1L, "Agendada");

        when(citaRepository.findByFechaHoraBetween(any(), any()))
                .thenReturn(List.of(cita));

        when(notificacionRepository.existsByUsuarioIdAndTipoAndMensaje(
                eq(1L), eq("Recordatorio"), anyString()))
                .thenReturn(true);

        recordatorioService.generarRecordatorios();

        verifyNoInteractions(notificacionService);
    }

    @Test
    @DisplayName("Sin citas proximas")
    void sinCitasProximas() {

        when(citaRepository.findByFechaHoraBetween(any(), any()))
                .thenReturn(List.of());

        recordatorioService.generarRecordatorios();

        verifyNoInteractions(notificacionService);
    }

    @Test
    @DisplayName("Omitir cita sin mascota")
    void citaSinMascota() {

        Cita cita = crearCita(1L, "Agendada");
        cita.setMascota(null);

        when(citaRepository.findByFechaHoraBetween(any(), any()))
                .thenReturn(List.of(cita));

        recordatorioService.generarRecordatorios();

        verifyNoInteractions(notificacionService);
    }

    @Test
    @DisplayName("Omitir mascota sin propietario")
    void mascotaSinPropietario() {

        Cita cita = crearCita(1L, "Agendada");
        cita.getMascota().setPropietario(null);

        when(citaRepository.findByFechaHoraBetween(any(), any()))
                .thenReturn(List.of(cita));

        recordatorioService.generarRecordatorios();

        verifyNoInteractions(notificacionService);
    }

    @Test
    @DisplayName("Generar recordatorios para varias citas")
    void multiplesRecordatorios() {

        Cita cita1 = crearCita(1L, "Agendada");
        Cita cita2 = crearCita(2L, "Confirmada");

        when(citaRepository.findByFechaHoraBetween(any(), any()))
                .thenReturn(List.of(cita1, cita2));

        recordatorioService.generarRecordatorios();

        verify(notificacionService, times(2))
                .enviarNotificacion(eq(1L), any());
    }
}
