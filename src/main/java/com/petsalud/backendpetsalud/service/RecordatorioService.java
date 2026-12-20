package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class RecordatorioService {

    private final CitaRepository citaRepository;
    private final NotificacionRepository notificacionRepository;
    private final NotificacionService notificacionService;

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public RecordatorioService(
            CitaRepository citaRepository,
            NotificacionRepository notificacionRepository,
            NotificacionService notificacionService) {

        this.citaRepository = citaRepository;
        this.notificacionRepository = notificacionRepository;
        this.notificacionService = notificacionService;
    }

    // Revision automatica cada 60 segundos
    @Scheduled(fixedDelay = 60000, initialDelay = 15000)
    @Transactional
    public void generarRecordatorios() {

        LocalDateTime ahora = LocalDateTime.now();

        List<Cita> citas = citaRepository
                .findByFechaHoraBetween(
                        ahora, ahora.plusHours(24));

        for (Cita cita : citas) {

            // Procesar solamente citas activas
            if (!"Agendada".equalsIgnoreCase(cita.getEstado())
                    && !"Confirmada".equalsIgnoreCase(cita.getEstado())) {
                continue;
            }

            if (cita.getMascota() == null ||
                    cita.getMascota().getPropietario() == null) {
                continue;
            }

            Usuario propietario =
                    cita.getMascota().getPropietario();

            String mensaje = String.format(
                    "Recordatorio de cita Nro. %d para %s el %s.",
                    cita.getId(),
                    cita.getMascota().getNombre(),
                    cita.getFechaHora().format(FORMATO)
            );

            // Evitar recordatorios repetidos
            boolean existe = notificacionRepository
                    .existsByUsuarioIdAndTipoAndMensaje(
                            propietario.getId(),
                            "Recordatorio",
                            mensaje);

            if (!existe) {

                Notificacion notificacion =
                        Notificacion.builder()
                                .tipo("Recordatorio")
                                .mensaje(mensaje)
                                .build();

                notificacionService.enviarNotificacion(
                        propietario.getId(),
                        notificacion);
            }
        }
    }
}
