
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;

import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class CitaServiceImpl implements CitaService {

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    @Autowired
    private RecompensaService recompensaService;

    private static final int PUNTOS_ATENCION = 10;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    // Estados permitidos para las citas

    private static final Set<String> ESTADOS_VALIDOS =
            Set.of(
                    "Agendada",
                    "Confirmada",
                    "Atendida",
                    "Completada",
                    "Cancelada"
            );

    @Override
    public Cita agendarCita(
            Long mascotaId,
            Long veterinarioId,
            LocalDateTime fechaHora,
            String motivo) {

        // VALIDACION 1: La fecha debe ser futura

        if (fechaHora == null
                || !fechaHora.isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "La fecha de la cita debe ser futura");
        }

        // VALIDACION 2: Comprobar existencia de la mascota

        Mascota mascota = mascotaRepository.findById(mascotaId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Mascota no encontrada"));

        // VALIDACION 3: Comprobar existencia del veterinario

        Usuario veterinario =
                usuarioRepository.findById(veterinarioId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Veterinario no encontrado"));

        // VALIDACION 4: Comprobar el rol del veterinario

        if (veterinario.getRol() != Rol.VETERINARIO) {

            throw new IllegalArgumentException(
                    "El usuario seleccionado no es veterinario");
        }

        // VALIDACION 5: Comprobar disponibilidad

        List<Cita> citasVeterinario =
                citaRepository.findByVeterinarioId(veterinarioId);

        boolean horarioOcupado = citasVeterinario.stream()
                .anyMatch(citaExistente ->

                        fechaHora.equals(
                                citaExistente.getFechaHora())

                        && !"Cancelada".equals(
                                citaExistente.getEstado())

                        && !"Completada".equals(
                                citaExistente.getEstado())

                        && !"Atendida".equals(
                                citaExistente.getEstado())
                );

        if (horarioOcupado) {

            throw new IllegalArgumentException(
                    "El veterinario no tiene disponibilidad en ese horario");
        }

        // Crear la cita si todas las validaciones pasan

        Cita cita = Cita.builder()
                .mascota(mascota)
                .veterinario(veterinario)
                .fechaHora(fechaHora)
                .motivo(motivo)
                .estado("Agendada")
                .build();

        return citaRepository.save(cita);
    }

    @Override
    public Optional<Cita> obtenerCitaPorId(Long id) {

        return citaRepository.findById(id);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public Cita actualizarEstadoCita(
            Long id, String nuevoEstado) {

        // VALIDACION 6: Comprobar que el estado sea valido

        if (nuevoEstado == null
                || !ESTADOS_VALIDOS.contains(nuevoEstado)) {

            throw new IllegalArgumentException(
                    "Estado de cita invalido");
        }

        // Comprobar existencia de la cita

        Cita cita = citaRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Cita no encontrada"));

        // Volver a leer bajo bloqueo incluso si el controlador ya consultó esta cita.
        entityManager.refresh(cita, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        boolean realizada = "Atendida".equals(nuevoEstado) || "Completada".equals(nuevoEstado);
        if (realizada && !Boolean.TRUE.equals(cita.getPuntosOtorgados())
                && cita.getMascota() != null && cita.getMascota().getPropietario() != null) {
            recompensaService.agregarRecompensa(cita.getMascota().getPropietario().getId(),
                    com.petsalud.backendpetsalud.entity.Recompensa.builder()
                            .puntos(PUNTOS_ATENCION)
                            .descripcion("Atención veterinaria N° " + cita.getId())
                            .build());
            cita.setPuntosOtorgados(true);
        }


        cita.setEstado(nuevoEstado);

        return citaRepository.save(cita);
    }

    @Override
    public void cancelarCita(Long id) {

        citaRepository.deleteById(id);
    }

    @Override
    public List<Cita> listarCitasPorMascota(Long mascotaId) {

        return citaRepository.findByMascotaId(mascotaId);
    }

    @Override
    public List<Cita> listarCitasPorVeterinario(
            Long veterinarioId) {

        return citaRepository.findByVeterinarioId(
                veterinarioId);
    }

    @Override
    public List<Cita> listarCitasEntreFechas(
            LocalDateTime inicio, LocalDateTime fin) {

        return citaRepository.findByFechaHoraBetween(
                inicio, fin);
    }

    @Override
    public List<Cita> listarTodasLasCitas() {
    return citaRepository.findAll();
    }
}
