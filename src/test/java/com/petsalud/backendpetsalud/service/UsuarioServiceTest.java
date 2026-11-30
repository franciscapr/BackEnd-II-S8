
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Spy
    private BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    @InjectMocks
    private UsuarioServiceImpl usuarioService;

    private Usuario usuario;

    @BeforeEach
    void preparar() {

        usuario = new Usuario();
        usuario.setNombre("Ana");
        usuario.setApellido("Perez");
        usuario.setEmail("ana@petsalud.cl");
        usuario.setPassword("123456");
        usuario.setRol(Rol.CLIENTE);
    }

    // TEST 1: Registro correcto

    @Test
    void registrarUsuarioCorrectamente() {

        when(usuarioRepository.findByEmail(usuario.getEmail()))
                .thenReturn(Optional.empty());

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Usuario resultado =
                usuarioService.registrarUsuario(usuario);

        assertNotNull(resultado);
        assertEquals("Ana", resultado.getNombre());
        assertEquals("ana@petsalud.cl", resultado.getEmail());
        assertEquals(Rol.CLIENTE, resultado.getRol());

        verify(passwordEncoder).encode("123456");
        verify(usuarioRepository).save(usuario);
    }

    // TEST 2: Email duplicado

    @Test
    void registrarUsuarioConEmailDuplicado() {

        when(usuarioRepository.findByEmail(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.registrarUsuario(usuario));

        assertEquals("El email ya está registrado",
                excepcion.getMessage());

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verifyNoInteractions(passwordEncoder);
    }

    // TEST 3: Obtener usuario por ID

    @Test
    void obtenerUsuarioPorIdCorrectamente() {

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        Optional<Usuario> resultado =
                usuarioService.obtenerUsuarioPorId(1L);

        assertTrue(resultado.isPresent());
        assertEquals(usuario, resultado.get());

        verify(usuarioRepository).findById(1L);
    }

    // TEST 4: Usuario inexistente

    @Test
    void obtenerUsuarioInexistente() {

        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        Optional<Usuario> resultado =
                usuarioService.obtenerUsuarioPorId(99L);

        assertTrue(resultado.isEmpty());

        verify(usuarioRepository).findById(99L);
    }

    // TEST 5: Obtener usuario por email

    @Test
    void obtenerUsuarioPorEmailCorrectamente() {

        when(usuarioRepository.findByEmail(usuario.getEmail()))
                .thenReturn(Optional.of(usuario));

        Optional<Usuario> resultado =
                usuarioService.obtenerUsuarioPorEmail(
                        usuario.getEmail());

        assertTrue(resultado.isPresent());
        assertEquals(usuario, resultado.get());

        verify(usuarioRepository)
                .findByEmail(usuario.getEmail());
    }

    // TEST 6: Email inexistente

    @Test
    void obtenerUsuarioPorEmailInexistente() {

        when(usuarioRepository.findByEmail("error@petsalud.cl"))
                .thenReturn(Optional.empty());

        Optional<Usuario> resultado =
                usuarioService.obtenerUsuarioPorEmail(
                        "error@petsalud.cl");

        assertTrue(resultado.isEmpty());

        verify(usuarioRepository)
                .findByEmail("error@petsalud.cl");
    }

    // TEST 7: Actualizar usuario

    @Test
    void actualizarUsuarioCorrectamente() {

        String passwordOriginal =
                new BCryptPasswordEncoder().encode("123456");

        usuario.setPassword(passwordOriginal);

        Usuario actualizado = new Usuario();
        actualizado.setNombre("Maria");
        actualizado.setApellido("Gonzalez");
        actualizado.setTelefono("123456789");
        actualizado.setDireccion("Vina del Mar");

        // Intento de modificar datos sensibles
        actualizado.setEmail("otro@petsalud.cl");
        actualizado.setPassword("nuevaPassword");
        actualizado.setRol(Rol.ADMIN);

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(usuario));

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Usuario resultado =
                usuarioService.actualizarUsuario(1L, actualizado);

        assertEquals("Maria", resultado.getNombre());
        assertEquals("Gonzalez", resultado.getApellido());
        assertEquals("123456789", resultado.getTelefono());
        assertEquals("Vina del Mar", resultado.getDireccion());

        // Los datos sensibles deben permanecer sin cambios

        assertEquals("ana@petsalud.cl", resultado.getEmail());
        assertEquals(passwordOriginal, resultado.getPassword());
        assertEquals(Rol.CLIENTE, resultado.getRol());

        verify(usuarioRepository).save(usuario);
        verifyNoInteractions(passwordEncoder);
    }

    // TEST 8: Actualizar usuario inexistente

    @Test
    void actualizarUsuarioInexistente() {

        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.actualizarUsuario(
                        99L, usuario));

        assertEquals("Usuario no encontrado",
                excepcion.getMessage());

        verify(usuarioRepository, never())
                .save(any(Usuario.class));
    }

    // TEST 9: Eliminar usuario

    @Test
    void eliminarUsuarioCorrectamente() {

        assertDoesNotThrow(
                () -> usuarioService.eliminarUsuario(1L));

        verify(usuarioRepository).deleteById(1L);
    }

    // TEST 10: Listar usuarios

    @Test
    void listarUsuariosCorrectamente() {

        when(usuarioRepository.findAll())
                .thenReturn(List.of(usuario));

        List<Usuario> resultado =
                usuarioService.listarUsuarios();

        assertEquals(1, resultado.size());
        assertEquals(usuario, resultado.get(0));

        verify(usuarioRepository).findAll();
    }

    // TEST 11: Lista de usuarios vacia

    @Test
    void listarUsuariosSinResultados() {

        when(usuarioRepository.findAll())
                .thenReturn(List.of());

        List<Usuario> resultado =
                usuarioService.listarUsuarios();

        assertTrue(resultado.isEmpty());

        verify(usuarioRepository).findAll();
    }

    // TEST 12: Verificar proteccion de password

    @Test
    void registrarUsuarioConPasswordCifrada() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String passwordOriginal = "123456";

        when(usuarioRepository.findByEmail(usuario.getEmail()))
                .thenReturn(Optional.empty());

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Usuario resultado =
                usuarioService.registrarUsuario(usuario);

        assertNotNull(resultado.getPassword());

        assertNotEquals(
                passwordOriginal,
                resultado.getPassword(),
                "La password no debe almacenarse en texto plano");

        assertTrue(encoder.matches(
                passwordOriginal,
                resultado.getPassword()));

        verify(passwordEncoder).encode(passwordOriginal);
        verify(usuarioRepository).save(usuario);
    }

    // TEST 13: Impedir registro como administrador

    @Test
    void impedirRegistroComoAdministrador() {

        usuario.setRol(Rol.ADMIN);

        when(usuarioRepository.findByEmail(usuario.getEmail()))
                .thenReturn(Optional.empty());

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Usuario resultado =
                usuarioService.registrarUsuario(usuario);

        assertEquals(Rol.CLIENTE, resultado.getRol());

        assertNotEquals(Rol.ADMIN, resultado.getRol());

        verify(usuarioRepository).save(usuario);
    }

    // TEST 14: Impedir registro como veterinario

    @Test
    void impedirRegistroComoVeterinario() {

        usuario.setRol(Rol.VETERINARIO);

        when(usuarioRepository.findByEmail(usuario.getEmail()))
                .thenReturn(Optional.empty());

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Usuario resultado =
                usuarioService.registrarUsuario(usuario);

        assertEquals(Rol.CLIENTE, resultado.getRol());

        assertNotEquals(Rol.VETERINARIO, resultado.getRol());

        verify(usuarioRepository).save(usuario);
    }
}
