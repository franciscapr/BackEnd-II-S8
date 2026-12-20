package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.function.Consumer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrevencionService {
    private final ExpedienteMedicoRepository expedientes;
    private final NotificacionService notificaciones;

    public PrevencionService(ExpedienteMedicoRepository expedientes,
                             NotificacionService notificaciones) {
        this.expedientes = expedientes;
        this.notificaciones = notificaciones;
    }

    @Scheduled(initialDelay = 20000, fixedDelay = 60000)
    @Transactional
    public void revisar() {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Santiago"));
        for (var e : expedientes.pendientes(hoy, hoy.plusDays(1))) {
            var mascota = e.getMascota();
            if (mascota == null || mascota.getPropietario() == null) continue;
            Long usuario = mascota.getPropietario().getId();
            String nombre = mascota.getNombre();
            avisar(usuario, nombre, hoy, "control", e.getProximoControl(),
                    e.getAvisoControl(), e::setAvisoControl);
            avisar(usuario, nombre, hoy, "vacunación", e.getProximaVacuna(),
                    e.getAvisoVacuna(), e::setAvisoVacuna);
            avisar(usuario, nombre, hoy, "desparasitación", e.getProximaDesparasitacion(),
                    e.getAvisoDesparasitacion(), e::setAvisoDesparasitacion);
        }
    }

    // La notificación y la marca del registro se guardan en la misma transacción.
    private void avisar(Long usuario, String nombre, LocalDate hoy, String tipo,
                        LocalDate fecha, Boolean enviado, Consumer<Boolean> marcar) {
        if (Boolean.TRUE.equals(enviado) || fecha == null || fecha.isBefore(hoy)
                || fecha.isAfter(hoy.plusDays(1))) return;
        String mensaje = "Recordatorio de " + tipo + " para " + nombre + " el " + fecha + ".";
        notificaciones.enviarNotificacion(usuario, Notificacion.builder()
                .tipo("Recordatorio").mensaje(mensaje).build());
        marcar.accept(true);
    }
}
