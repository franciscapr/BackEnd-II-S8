
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;

import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ExpedienteMedicoServiceImpl
        implements ExpedienteMedicoService {

    @Autowired
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Override
    public ExpedienteMedico agregarRegistro(
            Long mascotaId,
            Long veterinarioId,
            ExpedienteMedico registro) {

        // VALIDACION 1: Comprobar que el registro exista

        if (registro == null) {

            throw new IllegalArgumentException(
                    "El registro medico es obligatorio");
        }

        // VALIDACION 2: Comprobar la descripcion

        if (registro.getDescripcion() == null
                || registro.getDescripcion().isBlank()) {

            throw new IllegalArgumentException(
                    "La descripcion es obligatoria");
        }

        // VALIDACION 3: Comprobar el diagnostico

        if (registro.getDiagnostico() == null
                || registro.getDiagnostico().isBlank()) {

            throw new IllegalArgumentException(
                    "El diagnostico es obligatorio");
        }

        // VALIDACION 4: Comprobar el tratamiento

        if (registro.getTratamiento() == null
                || registro.getTratamiento().isBlank()) {

            throw new IllegalArgumentException(
                    "El tratamiento es obligatorio");
        }

        // VALIDACION 5: Comprobar existencia de la mascota

        Mascota mascota = mascotaRepository.findById(mascotaId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Mascota no encontrada"));

        // VALIDACION 6: Comprobar existencia del veterinario

        Usuario veterinario =
                usuarioRepository.findById(veterinarioId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Veterinario no encontrado"));

        // VALIDACION 7: Comprobar el rol del veterinario

        if (veterinario.getRol() != Rol.VETERINARIO) {

            throw new IllegalArgumentException(
                    "El usuario seleccionado no es veterinario");
        }

        // Asignar relaciones solamente cuando
        // todas las validaciones sean correctas

        registro.setMascota(mascota);

        registro.setVeterinario(veterinario);

        // Asignar fecha automaticamente

        registro.setFecha(LocalDateTime.now());

        // Guardar expediente medico

        return expedienteMedicoRepository.save(registro);
    }

    @Override
    public Optional<ExpedienteMedico> obtenerRegistroPorId(
            Long id) {

        return expedienteMedicoRepository.findById(id);
    }

    @Override
    public List<ExpedienteMedico> listarRegistrosPorMascota(
            Long mascotaId) {

        return expedienteMedicoRepository
                .findByMascotaId(mascotaId);
    }

    @Override
    public void eliminarRegistro(Long id) {

        expedienteMedicoRepository.deleteById(id);
    }

    // SEMANA 8: Listar todos los expedientes médicos

    @Override
    public List<ExpedienteMedico> listarTodosLosExpedientes() {

    return expedienteMedicoRepository.findAll();
    }
}
