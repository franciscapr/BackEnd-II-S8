package com.petsalud.backendpetsalud.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.Set;

@RestControllerAdvice(basePackages = "com.petsalud.backendpetsalud.controller")
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Mensajes de validacion definidos por nuestros servicios.
    // No se exponen mensajes arbitrarios de excepciones internas.
    private static final Set<String> VALIDACIONES = Set.of(
            "La fecha de la cita debe ser futura",
            "Mascota no encontrada",
            "Veterinario no encontrado",
            "El usuario seleccionado no es veterinario",
            "El veterinario no tiene disponibilidad en ese horario",
            "Estado de cita invalido",
            "Cita no encontrada",
            "Propietario no encontrado",
            "El propietario debe tener rol CLIENTE",
            "No se puede eliminar una mascota con citas asociadas",
            "No se puede eliminar una mascota con expedientes medicos asociados",
            "Los datos de la mascota son obligatorios",
            "El nombre de la mascota es obligatorio",
            "La especie de la mascota es obligatoria",
            "La fecha de nacimiento no puede ser futura",
            "El registro medico es obligatorio",
            "La descripcion es obligatoria",
            "El diagnostico es obligatorio",
            "El tratamiento es obligatorio",
            "El email ya está registrado",
            "Usuario no encontrado",
            "La venta debe contener al menos un producto",
            "Algunos productos no fueron encontrados",
            "El producto ya existe",
            "Producto no encontrado"
    );

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> manejarArgumentoInvalido(
            IllegalArgumentException excepcion) {
        String mensaje = excepcion.getMessage();

        if (mensaje != null && VALIDACIONES.contains(mensaje)) {
            return respuesta(HttpStatus.BAD_REQUEST, mensaje);
        }

        // Las validaciones de ventas incluyen el nombre del producto.
        // Devolvemos un mensaje fijo, sin copiar datos arbitrarios.
        if (mensaje != null && mensaje.startsWith("El producto ")) {
            if (mensaje.endsWith(" no tiene stock disponible")) {
                return respuesta(HttpStatus.BAD_REQUEST,
                        "Uno de los productos no tiene stock disponible");
            }
            if (mensaje.endsWith(" tiene un precio invalido")) {
                return respuesta(HttpStatus.BAD_REQUEST,
                        "Uno de los productos tiene un precio invalido");
            }
        }

        // Una IllegalArgumentException inesperada no es necesariamente
        // un error del cliente. Se registra solo en el servidor.
        log.error("Excepcion interna no reconocida en PETSALUD", excepcion);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno en la API");
    }

    private ResponseEntity<Map<String, Object>> respuesta(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "status", estado.value(),
                        "error", estado.getReasonPhrase(),
                        "message", mensaje));
    }
}
