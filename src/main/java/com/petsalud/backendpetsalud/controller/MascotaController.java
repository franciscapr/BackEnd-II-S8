
package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.MascotaService;
import com.petsalud.backendpetsalud.service.UsuarioService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/mascotas")
public class MascotaController {

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private UsuarioService usuarioService;

    // Verificar si el usuario es administrador

    private boolean esAdministrador(
            Authentication authentication) {

        return authentication.getAuthorities()
                .stream()
                .anyMatch(autoridad ->
                        autoridad.getAuthority().equals("ADMIN"));
    }

    // Verificar si el usuario tiene rol CLIENTE

    private boolean esCliente(
            Authentication authentication) {

        return authentication.getAuthorities()
                .stream()
                .anyMatch(autoridad ->
                        autoridad.getAuthority().equals("CLIENTE"));
    }

    // Verificar acceso mediante la identidad del propietario

    private boolean tienePermisoPropietario(
            Long propietarioId,
            Authentication authentication) {

        if (esAdministrador(authentication)) {
            return true;
        }

        if (!esCliente(authentication)) {
            return false;
        }

        Optional<Usuario> propietario =
                usuarioService.obtenerUsuarioPorId(propietarioId);

        return propietario
                .map(usuario -> authentication.getName()
                        .equals(usuario.getEmail()))
                .orElse(false);
    }

    // Verificar propiedad de una mascota

    private boolean tienePermisoMascota(
            Mascota mascota,
            Authentication authentication) {

        if (esAdministrador(authentication)) {
            return true;
        }

        if (!esCliente(authentication)) {
            return false;
        }

        return mascota.getPropietario() != null
                && authentication.getName().equals(
                        mascota.getPropietario().getEmail());
    }

    // Registrar mascota

    @PostMapping("/propietario/{propietarioId}")
    public ResponseEntity<Mascota> registrarMascota(
            @PathVariable Long propietarioId,
            @RequestBody Mascota mascota,
            Authentication authentication) {

        if (!tienePermisoPropietario(
                propietarioId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        Mascota nuevaMascota =
                mascotaService.registrarMascota(
                        mascota, propietarioId);

        return ResponseEntity.ok(nuevaMascota);
    }

    // Consultar mascota por ID

    @GetMapping("/{id}")
    public ResponseEntity<Mascota> obtenerMascotaPorId(
            @PathVariable Long id,
            Authentication authentication) {

        Optional<Mascota> mascota =
                mascotaService.obtenerMascotaPorId(id);

        if (mascota.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (!tienePermisoMascota(
                mascota.get(), authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        return ResponseEntity.ok(mascota.get());
    }

    // Actualizar mascota

    @PutMapping("/{id}")
    public ResponseEntity<Mascota> actualizarMascota(
            @PathVariable Long id,
            @RequestBody Mascota mascota,
            Authentication authentication) {

        Optional<Mascota> mascotaExistente =
                mascotaService.obtenerMascotaPorId(id);

        if (mascotaExistente.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (!tienePermisoMascota(
                mascotaExistente.get(), authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        Mascota mascotaActualizada =
                mascotaService.actualizarMascota(
                        id, mascota);

        return ResponseEntity.ok(mascotaActualizada);
    }

    // Eliminar mascota

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarMascota(
            @PathVariable Long id,
            Authentication authentication) {

        Optional<Mascota> mascota =
                mascotaService.obtenerMascotaPorId(id);

        if (mascota.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (!tienePermisoMascota(
                mascota.get(), authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        mascotaService.eliminarMascota(id);

        return ResponseEntity.noContent().build();
    }

    // Listar mascotas por propietario

    @GetMapping("/propietario/{propietarioId}")
    public ResponseEntity<List<Mascota>>
            listarMascotasPorPropietario(
                    @PathVariable Long propietarioId,
                    Authentication authentication) {

        if (!tienePermisoPropietario(
                propietarioId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        List<Mascota> mascotas =
                mascotaService.listarMascotasPorPropietario(
                        propietarioId);

        return ResponseEntity.ok(mascotas);
    }
}
