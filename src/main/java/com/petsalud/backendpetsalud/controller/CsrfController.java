package com.petsalud.backendpetsalud.controller;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Seguridad")
public class CsrfController {

    @Operation(summary = "Obtener token CSRF")
    @GetMapping("/api/csrf")
    public CsrfToken obtenerToken(CsrfToken csrfToken) {
        return csrfToken;
    }
}