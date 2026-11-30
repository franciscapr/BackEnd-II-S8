
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;

import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class MascotaServiceImpl implements MascotaService {

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;


    // REGISTRAR MASCOTA

    @Override
    public Mascota registrarMascota(
            Mascota mascota, Long propietarioId) {

        // Validar datos de la mascota

        validarDatosMascota(mascota);

        // Comprobar existencia del propietario

        Usuario propietario =
                usuarioRepository.findById(propietarioId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Propietario no encontrado"));

        // Validar rol del propietario

        if (propietario.getRol() != Rol.CLIENTE) {

            throw new IllegalArgumentException(
                    "El propietario debe tener rol CLIENTE");
        }

        // Asignar propietario

        mascota.setPropietario(propietario);

        // Guardar mascota

        return mascotaRepository.save(mascota);
    }


    // OBTENER MASCOTA POR ID

    @Override
    public Optional<Mascota> obtenerMascotaPorId(Long id) {

        return mascotaRepository.findById(id);
    }


    // ACTUALIZAR MASCOTA

    @Override
    public Mascota actualizarMascota(
            Long id, Mascota mascotaActualizada) {

        // Validar los nuevos datos antes de modificar

        validarDatosMascota(mascotaActualizada);

        // Comprobar existencia de la mascota

        Mascota mascota = mascotaRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Mascota no encontrada"));

        // Actualizar solamente los atributos permitidos

        mascota.setNombre(
                mascotaActualizada.getNombre());

        mascota.setEspecie(
                mascotaActualizada.getEspecie());

        mascota.setRaza(
                mascotaActualizada.getRaza());

        mascota.setFechaNacimiento(
                mascotaActualizada.getFechaNacimiento());

        mascota.setSexo(
                mascotaActualizada.getSexo());

        // No modificar propietario, citas ni expedientes

        return mascotaRepository.save(mascota);
    }


    // ELIMINAR MASCOTA

    @Override
    @Transactional
    public void eliminarMascota(Long id) {

        // Comprobar existencia de la mascota

        Mascota mascota = mascotaRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Mascota no encontrada"));

        // Impedir eliminacion si tiene citas asociadas

        if (mascota.getCitas() != null
                && !mascota.getCitas().isEmpty()) {

            throw new IllegalArgumentException(
                    "No se puede eliminar una mascota con citas asociadas");
        }

        // Impedir eliminacion si tiene expedientes medicos

        if (mascota.getExpedientesMedicos() != null
                && !mascota.getExpedientesMedicos().isEmpty()) {

            throw new IllegalArgumentException(
                    "No se puede eliminar una mascota con expedientes medicos asociados");
        }

        // Eliminar solamente si no tiene registros asociados

        mascotaRepository.deleteById(id);
    }


    // LISTAR MASCOTAS POR PROPIETARIO

    @Override
    public List<Mascota> listarMascotasPorPropietario(
            Long propietarioId) {

        return mascotaRepository
                .findByPropietarioId(propietarioId);
    }


    // METODO PRIVADO PARA VALIDAR DATOS

    private void validarDatosMascota(Mascota mascota) {

        // VALIDACION 1: Mascota no nula

        if (mascota == null) {

            throw new IllegalArgumentException(
                    "Los datos de la mascota son obligatorios");
        }

        // VALIDACION 2: Nombre obligatorio

        if (mascota.getNombre() == null
                || mascota.getNombre().isBlank()) {

            throw new IllegalArgumentException(
                    "El nombre de la mascota es obligatorio");
        }

        // VALIDACION 3: Especie obligatoria

        if (mascota.getEspecie() == null
                || mascota.getEspecie().isBlank()) {

            throw new IllegalArgumentException(
                    "La especie de la mascota es obligatoria");
        }

        // VALIDACION 4: Fecha de nacimiento valida

        if (mascota.getFechaNacimiento() != null
                && mascota.getFechaNacimiento()
                        .isAfter(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "La fecha de nacimiento no puede ser futura");
        }
    }
}
