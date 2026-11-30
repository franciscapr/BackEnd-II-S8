
package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Usuario;

import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import com.petsalud.backendpetsalud.service.CitaService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@RestController
@RequestMapping("/api/expedientes")
public class ExpedienteMedicoController {

    @Autowired
    private ExpedienteMedicoService expedienteMedicoService;

    @Autowired
    private CitaService citaService;

    // Estados que permiten establecer una relacion
    // entre el veterinario y el paciente

    private static final Set<String> ESTADOS_AUTORIZADOS =
            Set.of(
                    "Agendada",
                    "Confirmada",
                    "Atendida",
                    "Completada"
            );


    // AGREGAR REGISTRO MEDICO

    @PostMapping
    public ResponseEntity<ExpedienteMedico> agregarRegistro(
            @RequestParam Long mascotaId,
            @RequestParam Long veterinarioId,
            @RequestBody ExpedienteMedico registro,
            Authentication authentication) {

        // Comprobar permiso para crear el expediente

        if (!esAdministrador(authentication)) {

            if (!esVeterinario(authentication)
                    || !tieneAsignacion(
                            mascotaId,
                            veterinarioId,
                            authentication)) {

                return ResponseEntity
                        .status(HttpStatus.FORBIDDEN)
                        .build();
            }
        }

        // Crear un registro nuevo utilizando solamente
        // los campos clinicos permitidos.
        // No aceptar identificadores ni relaciones
        // proporcionadas en el cuerpo de la solicitud.

        ExpedienteMedico registroSeguro =
                ExpedienteMedico.builder()
                        .descripcion(
                                registro.getDescripcion())
                        .diagnostico(
                                registro.getDiagnostico())
                        .tratamiento(
                                registro.getTratamiento())
                        .build();

        ExpedienteMedico nuevoRegistro =
                expedienteMedicoService.agregarRegistro(
                        mascotaId,
                        veterinarioId,
                        registroSeguro);

        return ResponseEntity.ok(nuevoRegistro);
    }


    // OBTENER REGISTRO POR ID

    @GetMapping("/{id}")
    public ResponseEntity<ExpedienteMedico> obtenerRegistroPorId(
            @PathVariable Long id,
            Authentication authentication) {

        Optional<ExpedienteMedico> resultado =
                expedienteMedicoService.obtenerRegistroPorId(id);

        // Comprobar existencia del expediente

        if (resultado.isEmpty()) {

            return ResponseEntity.notFound().build();
        }

        ExpedienteMedico registro = resultado.get();

        // Comprobar permiso de acceso

        if (!esAdministrador(authentication)) {

            if (registro.getMascota() == null
                    || !tienePermisoMascota(
                            registro.getMascota().getId(),
                            authentication)) {

                return ResponseEntity
                        .status(HttpStatus.FORBIDDEN)
                        .build();
            }
        }

        return ResponseEntity.ok(registro);
    }


    // LISTAR REGISTROS POR MASCOTA

    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<List<ExpedienteMedico>>
            listarRegistrosPorMascota(
                    @PathVariable Long mascotaId,
                    Authentication authentication) {

        // Comprobar autorizacion sobre el paciente

        if (!tienePermisoMascota(
                mascotaId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        List<ExpedienteMedico> registros =
                expedienteMedicoService
                        .listarRegistrosPorMascota(mascotaId);

        return ResponseEntity.ok(registros);
    }


    // ELIMINAR REGISTRO MEDICO

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarRegistro(
            @PathVariable Long id,
            Authentication authentication) {

        // Solamente los administradores pueden eliminar

        if (!esAdministrador(authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        expedienteMedicoService.eliminarRegistro(id);

        return ResponseEntity.noContent().build();
    }


    // METODOS PRIVADOS DE AUTORIZACION

    private boolean esAdministrador(
            Authentication authentication) {

        return tieneRol(authentication, "ADMIN");
    }


    private boolean esVeterinario(
            Authentication authentication) {

        return tieneRol(authentication, "VETERINARIO");
    }


    private boolean tieneRol(
            Authentication authentication,
            String rol) {

        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                rol.equals(
                                        authority.getAuthority()));
    }


    // COMPROBAR IDENTIDAD DEL VETERINARIO

    private boolean correspondeAlVeterinario(
            Usuario veterinario,
            Authentication authentication) {

        return authentication != null
                && veterinario != null
                && veterinario.getEmail() != null
                && veterinario.getEmail()
                        .equals(authentication.getName());
    }


    // COMPROBAR ESTADO DE LA CITA

    private boolean citaAutorizaAcceso(Cita cita) {

        return cita.getEstado() != null
                && ESTADOS_AUTORIZADOS.contains(
                        cita.getEstado());
    }


    // COMPROBAR PERMISO SOBRE UNA MASCOTA

    private boolean tienePermisoMascota(
            Long mascotaId,
            Authentication authentication) {

        // Administrador tiene acceso administrativo

        if (esAdministrador(authentication)) {

            return true;
        }

        // Solamente veterinarios pueden continuar

        if (!esVeterinario(authentication)
                || mascotaId == null) {

            return false;
        }

        List<Cita> citas =
                citaService.listarCitasPorMascota(mascotaId);

        // Buscar una cita autorizada que corresponda
        // al veterinario autenticado

        return citas.stream().anyMatch(cita ->

                citaAutorizaAcceso(cita)

                && cita.getMascota() != null

                && mascotaId.equals(
                        cita.getMascota().getId())

                && correspondeAlVeterinario(
                        cita.getVeterinario(),
                        authentication)
        );
    }


    // COMPROBAR ASIGNACION E IDENTIDAD DEL PROFESIONAL

    private boolean tieneAsignacion(
            Long mascotaId,
            Long veterinarioId,
            Authentication authentication) {

        if (mascotaId == null || veterinarioId == null) {

            return false;
        }

        List<Cita> citas =
                citaService.listarCitasPorMascota(mascotaId);

        return citas.stream().anyMatch(cita ->

                citaAutorizaAcceso(cita)

                && cita.getMascota() != null

                && mascotaId.equals(
                        cita.getMascota().getId())

                && cita.getVeterinario() != null

                && veterinarioId.equals(
                        cita.getVeterinario().getId())

                && correspondeAlVeterinario(
                        cita.getVeterinario(),
                        authentication)
        );
    }
}
