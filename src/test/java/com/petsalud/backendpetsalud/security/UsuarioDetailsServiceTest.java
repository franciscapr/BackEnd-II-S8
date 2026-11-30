
package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UsuarioDetailsService usuarioDetailsService;

    private Usuario usuario;

    @BeforeEach
    void preparar() {

        usuario = new Usuario();
        usuario.setEmail("cliente@petsalud.cl");
        usuario.setPassword("123456");
        usuario.setRol(Rol.CLIENTE);
    }

    // TEST 1: Usuario existente

    @Test
    void cargarUsuarioCorrectamente() {

        when(usuarioRepository.findByEmail("cliente@petsalud.cl"))
                .thenReturn(Optional.of(usuario));

        UserDetails resultado =
                usuarioDetailsService.loadUserByUsername(
                        "cliente@petsalud.cl");

        assertNotNull(resultado);
        assertEquals("cliente@petsalud.cl",
                resultado.getUsername());

        assertInstanceOf(UsuarioDetails.class, resultado);

        verify(usuarioRepository)
                .findByEmail("cliente@petsalud.cl");
    }

    // TEST 2: Usuario inexistente

    @Test
    void cargarUsuarioInexistente() {

        when(usuarioRepository.findByEmail("error@petsalud.cl"))
                .thenReturn(Optional.empty());

        UsernameNotFoundException excepcion = assertThrows(
                UsernameNotFoundException.class,
                () -> usuarioDetailsService.loadUserByUsername(
                        "error@petsalud.cl"));

        assertEquals(
                "Usuario no encontrado con email: error@petsalud.cl",
                excepcion.getMessage());

        verify(usuarioRepository)
                .findByEmail("error@petsalud.cl");
    }

    // TEST 3: Rol CLIENTE

    @Test
    void cargarUsuarioConRolCliente() {

        usuario.setRol(Rol.CLIENTE);

        when(usuarioRepository.findByEmail(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));

        UserDetails resultado =
                usuarioDetailsService.loadUserByUsername(
                        usuario.getEmail());

        assertTrue(resultado.getAuthorities().stream()
                .anyMatch(autoridad ->
                        autoridad.getAuthority().equals("CLIENTE")));
    }

    // TEST 4: Rol VETERINARIO

    @Test
    void cargarUsuarioConRolVeterinario() {

        usuario.setRol(Rol.VETERINARIO);

        when(usuarioRepository.findByEmail(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));

        UserDetails resultado =
                usuarioDetailsService.loadUserByUsername(
                        usuario.getEmail());

        assertTrue(resultado.getAuthorities().stream()
                .anyMatch(autoridad ->
                        autoridad.getAuthority().equals("VETERINARIO")));
    }

    // TEST 5: Rol ADMIN

    @Test
    void cargarUsuarioConRolAdministrador() {

        usuario.setRol(Rol.ADMIN);

        when(usuarioRepository.findByEmail(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));

        UserDetails resultado =
                usuarioDetailsService.loadUserByUsername(
                        usuario.getEmail());

        assertTrue(resultado.getAuthorities().stream()
                .anyMatch(autoridad ->
                        autoridad.getAuthority().equals("ADMIN")));
    }

    // TEST 6: Recuperar password cifrada

    @Test
    void recuperarPasswordCifradaCorrectamente() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String passwordOriginal = "123456";
        String passwordCifrada = encoder.encode(passwordOriginal);

        usuario.setPassword(passwordCifrada);

        when(usuarioRepository.findByEmail(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));

        UserDetails resultado =
                usuarioDetailsService.loadUserByUsername(
                        usuario.getEmail());

        assertNotEquals(passwordOriginal,
                resultado.getPassword());

        assertEquals(passwordCifrada,
                resultado.getPassword());

        assertTrue(encoder.matches(
                passwordOriginal,
                resultado.getPassword()));
    }
}
