
package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.VentaService;
import com.petsalud.backendpetsalud.service.UsuarioService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/ventas")
public class VentaController {

    @Autowired
    private VentaService ventaService;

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

    // Verificar si el usuario es cliente

    private boolean esCliente(
            Authentication authentication) {

        return authentication.getAuthorities()
                .stream()
                .anyMatch(autoridad ->
                        autoridad.getAuthority().equals("CLIENTE"));
    }

    // Verificar identidad del usuario

    private boolean tienePermisoUsuario(
            Long usuarioId,
            Authentication authentication) {

        if (esAdministrador(authentication)) {
            return true;
        }

        if (!esCliente(authentication)) {
            return false;
        }

        Optional<Usuario> usuario =
                usuarioService.obtenerUsuarioPorId(usuarioId);

        return usuario
                .map(u -> authentication.getName()
                        .equals(u.getEmail()))
                .orElse(false);
    }

    // Verificar propiedad de una venta

    private boolean tienePermisoVenta(
            Venta venta,
            Authentication authentication) {

        if (esAdministrador(authentication)) {
            return true;
        }

        if (!esCliente(authentication)) {
            return false;
        }

        return venta.getUsuario() != null
                && authentication.getName().equals(
                        venta.getUsuario().getEmail());
    }

    // Realizar una venta

    @PostMapping
    public ResponseEntity<Venta> realizarVenta(
            @RequestParam Long usuarioId,
            @RequestBody List<Long> productosIds,
            Authentication authentication) {

        if (!tienePermisoUsuario(
                usuarioId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        Venta nuevaVenta =
                ventaService.realizarVenta(
                        usuarioId, productosIds);

        return ResponseEntity.ok(nuevaVenta);
    }

    // Consultar una venta por ID

    @GetMapping("/{id}")
    public ResponseEntity<Venta> obtenerVentaPorId(
            @PathVariable Long id,
            Authentication authentication) {

        Optional<Venta> venta =
                ventaService.obtenerVentaPorId(id);

        if (venta.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (!tienePermisoVenta(
                venta.get(), authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        return ResponseEntity.ok(venta.get());
    }

    // Listar ventas de un usuario

    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<List<Venta>> listarVentasPorUsuario(
            @PathVariable Long usuarioId,
            Authentication authentication) {

        if (!tienePermisoUsuario(
                usuarioId, authentication)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .build();
        }

        List<Venta> ventas =
                ventaService.listarVentasPorUsuario(usuarioId);

        return ResponseEntity.ok(ventas);
    }

    // Listar todas las ventas

    @GetMapping
    public ResponseEntity<List<Venta>> listarTodasLasVentas() {

        List<Venta> ventas =
                ventaService.listarTodasLasVentas();

        return ResponseEntity.ok(ventas);
    }
}
