
package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;

import com.petsalud.backendpetsalud.service.CitaService;
import com.petsalud.backendpetsalud.service.MascotaService;
import com.petsalud.backendpetsalud.service.UsuarioService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/citas")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private UsuarioService usuarioService;


    // AGENDAR CITA

    @PostMapping
    public ResponseEntity<Cita> agendarCita(
            @RequestParam Long mascotaId,
            @RequestParam Long veterinarioId,
            @RequestParam String fechaHora,
            @RequestParam String motivo,
            Authentication authentication) {

        // Comprobar permiso sobre la mascota

        if (!tienePermisoMascota(
                mascotaId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        // Validar formato de fecha

        LocalDateTime fechaHoraParsed;

        try {

            fechaHoraParsed =
                    LocalDateTime.parse(fechaHora);

        } catch (DateTimeParseException excepcion) {

            return ResponseEntity.badRequest().build();
        }

        Cita nuevaCita = citaService.agendarCita(
                mascotaId,
                veterinarioId,
                fechaHoraParsed,
                motivo);

        return ResponseEntity.ok(nuevaCita);
    }


    // OBTENER CITA POR ID

    @GetMapping("/{id}")
    public ResponseEntity<Cita> obtenerCitaPorId(
            @PathVariable Long id,
            Authentication authentication) {

        Optional<Cita> resultado =
                citaService.obtenerCitaPorId(id);

        if (resultado.isEmpty()) {

            return ResponseEntity.notFound().build();
        }

        Cita cita = resultado.get();

        if (!tienePermisoCita(cita, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        return ResponseEntity.ok(cita);
    }


    // ACTUALIZAR ESTADO DE CITA

    @PutMapping("/{id}/estado")
    public ResponseEntity<Cita> actualizarEstadoCita(
            @PathVariable Long id,
            @RequestParam String estado,
            Authentication authentication) {

        // Solamente veterinarios y administradores

        if (!esAdministrador(authentication)
                && !esVeterinario(authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        Optional<Cita> resultado =
                citaService.obtenerCitaPorId(id);

        if (resultado.isEmpty()) {

            return ResponseEntity.notFound().build();
        }

        Cita cita = resultado.get();

        // Verificar profesional asignado

        if (!tienePermisoCita(cita, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        Cita citaActualizada =
                citaService.actualizarEstadoCita(
                        id, estado);

        return ResponseEntity.ok(citaActualizada);
    }


    // CANCELAR CITA

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelarCita(
            @PathVariable Long id,
            Authentication authentication) {

        Optional<Cita> resultado =
                citaService.obtenerCitaPorId(id);

        if (resultado.isEmpty()) {

            return ResponseEntity.notFound().build();
        }

        Cita cita = resultado.get();

        if (!tienePermisoCita(cita, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        citaService.cancelarCita(id);

        return ResponseEntity.noContent().build();
    }


    // LISTAR CITAS POR MASCOTA

    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<List<Cita>> listarCitasPorMascota(
            @PathVariable Long mascotaId,
            Authentication authentication) {

        if (!tienePermisoMascota(
                mascotaId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        List<Cita> citas =
                citaService.listarCitasPorMascota(
                        mascotaId);

        return ResponseEntity.ok(citas);
    }


    // LISTAR CITAS POR VETERINARIO

    @GetMapping("/veterinario/{veterinarioId}")
    public ResponseEntity<List<Cita>>
            listarCitasPorVeterinario(
                    @PathVariable Long veterinarioId,
                    Authentication authentication) {

        if (!tienePermisoVeterinario(
                veterinarioId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        List<Cita> citas =
                citaService.listarCitasPorVeterinario(
                        veterinarioId);

        return ResponseEntity.ok(citas);
    }


    // LISTAR CITAS ENTRE FECHAS

    @GetMapping("/entre-fechas")
    public ResponseEntity<List<Cita>> listarCitasEntreFechas(
            @RequestParam String inicio,
            @RequestParam String fin,
            Authentication authentication) {

        // Solamente administradores

        if (!esAdministrador(authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        LocalDateTime inicioParsed;
        LocalDateTime finParsed;

        try {

            inicioParsed = LocalDateTime.parse(inicio);
            finParsed = LocalDateTime.parse(fin);

        } catch (DateTimeParseException excepcion) {

            return ResponseEntity.badRequest().build();
        }

        if (inicioParsed.isAfter(finParsed)) {

            return ResponseEntity.badRequest().build();
        }

        List<Cita> citas =
                citaService.listarCitasEntreFechas(
                        inicioParsed, finParsed);

        return ResponseEntity.ok(citas);
    }


    // METODOS PRIVADOS DE AUTORIZACION

    private boolean esAdministrador(
            Authentication authentication) {

        return tieneRol(authentication, "ADMIN");
    }


    private boolean esCliente(
            Authentication authentication) {

        return tieneRol(authentication, "CLIENTE");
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


    // COMPROBAR IDENTIDAD DEL USUARIO

    private boolean correspondeAlUsuario(
            Usuario usuario,
            Authentication authentication) {

        return authentication != null
                && usuario != null
                && usuario.getEmail() != null
                && usuario.getEmail()
                        .equals(authentication.getName());
    }


    // COMPROBAR PROPIEDAD DE LA MASCOTA

    private boolean tienePermisoMascota(
            Long mascotaId,
            Authentication authentication) {

        if (esAdministrador(authentication)) {

            return true;
        }

        if (!esCliente(authentication)) {

            return false;
        }

        Optional<Mascota> resultado =
                mascotaService.obtenerMascotaPorId(
                        mascotaId);

        return resultado.map(mascota ->
                correspondeAlUsuario(
                        mascota.getPropietario(),
                        authentication))
                .orElse(false);
    }


    // COMPROBAR PERMISO SOBRE UNA CITA

    private boolean tienePermisoCita(
            Cita cita,
            Authentication authentication) {

        if (esAdministrador(authentication)) {

            return true;
        }

        // Cliente: comprobar propietario de mascota

        if (esCliente(authentication)) {

            return cita.getMascota() != null
                    && correspondeAlUsuario(
                            cita.getMascota()
                                    .getPropietario(),
                            authentication);
        }

        // Veterinario: comprobar profesional asignado

        if (esVeterinario(authentication)) {

            return correspondeAlUsuario(
                    cita.getVeterinario(),
                    authentication);
        }

        return false;
    }


    // COMPROBAR PROPIEDAD DE AGENDA VETERINARIA

    private boolean tienePermisoVeterinario(
            Long veterinarioId,
            Authentication authentication) {

        if (esAdministrador(authentication)) {

            return true;
        }

        if (!esVeterinario(authentication)) {

            return false;
        }

        Optional<Usuario> resultado =
                usuarioService.obtenerUsuarioPorId(
                        veterinarioId);

        return resultado.map(usuario ->
                correspondeAlUsuario(
                        usuario, authentication))
                .orElse(false);
    }
}
