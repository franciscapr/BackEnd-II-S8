package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.security.JwtConfig;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.time.Instant;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Autenticacion",
     description = "Autenticacion de usuarios mediante JWT")
public class LoginController {

    private static final long TTL_SECONDS = 900;

    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;

    public LoginController(
            AuthenticationManager authenticationManager,
            JwtEncoder jwtEncoder) {

        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
    }

    // Datos requeridos para iniciar sesion
    public record LoginRequest(
            String email,
            String password) {}

    // Respuesta entregada al usuario autenticado
    public record LoginResponse(
            String access_token,
            String token_type,
            long expires_in) {}

    @Operation(
        summary = "Iniciar sesion",
        description = "Valida las credenciales y genera un JWT valido por 15 minutos"
    )
    @SecurityRequirements
    @PostMapping(value = "/login", consumes = "application/json")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request) {

        // Validacion de campos obligatorios
        if (request.email() == null ||
                request.email().isBlank() ||
                request.password() == null ||
                request.password().isBlank()) {

            return ResponseEntity.badRequest().build();
        }

        Authentication authentication;

        try {

            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            request.email().trim(),
                            request.password()
                    )
            );

        } catch (AuthenticationException ex) {

            return ResponseEntity.status(401).build();
        }

        Instant now = Instant.now();

        // Construccion de los datos del token
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .subject(authentication.getName())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(TTL_SECONDS))
                .claim("roles",
                        authentication.getAuthorities()
                                .stream()
                                .map(GrantedAuthority::getAuthority)
                                .toList())
                .build();

        // Firma del token mediante HS256
        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new LoginResponse(
                        token,
                        "Bearer",
                        TTL_SECONDS
                ));
    }
}
