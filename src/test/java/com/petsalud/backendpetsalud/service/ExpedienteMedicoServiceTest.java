
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;

import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpedienteMedicoServiceTest {

    @Mock
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ExpedienteMedicoServiceImpl expedienteMedicoService;

    private ExpedienteMedico registro;
    private Mascota mascota;
    private Usuario veterinario;

    @BeforeEach
    void preparar() {

        // Preparar mascota

        mascota = new Mascota();
        mascota.setId(1L);
        mascota.setNombre("Luna");

        // Preparar veterinario valido

        veterinario = new Usuario();
        veterinario.setId(2L);
        veterinario.setNombre("Carlos");
        veterinario.setEmail("carlos@petsalud.cl");
        veterinario.setRol(Rol.VETERINARIO);

        // Preparar expediente clinico completo

        registro = new ExpedienteMedico();
        registro.setDescripcion("Control veterinario");
        registro.setDiagnostico("Paciente saludable");
        registro.setTratamiento("No requiere tratamiento");
    }

    // TEST 1: Agregar registro correctamente

    @Test
    void agregarRegistroCorrectamente() {

        // Arrange

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        when(expedienteMedicoRepository.save(
                any(ExpedienteMedico.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        LocalDateTime antes = LocalDateTime.now();

        // Act

        ExpedienteMedico resultado =
                expedienteMedicoService.agregarRegistro(
                        1L, 2L, registro);

        LocalDateTime despues = LocalDateTime.now();

        // Assert

        assertNotNull(resultado);
        assertSame(registro, resultado);

        assertEquals(mascota, resultado.getMascota());
        assertEquals(veterinario, resultado.getVeterinario());

        assertEquals("Control veterinario",
                resultado.getDescripcion());

        assertEquals("Paciente saludable",
                resultado.getDiagnostico());

        assertEquals("No requiere tratamiento",
                resultado.getTratamiento());

        assertEquals(Rol.VETERINARIO,
                resultado.getVeterinario().getRol());

        assertNotNull(resultado.getFecha());

        assertFalse(resultado.getFecha().isBefore(antes));
        assertFalse(resultado.getFecha().isAfter(despues));

        verify(mascotaRepository).findById(1L);
        verify(usuarioRepository).findById(2L);
        verify(expedienteMedicoRepository).save(registro);
    }

    // TEST 2: Mascota inexistente

    @Test
    void agregarRegistroConMascotaInexistente() {

        when(mascotaRepository.findById(99L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(
                        99L, 2L, registro));

        assertEquals("Mascota no encontrada",
                excepcion.getMessage());

        verifyNoInteractions(usuarioRepository);

        verify(expedienteMedicoRepository, never())
                .save(any(ExpedienteMedico.class));
    }

    // TEST 3: Veterinario inexistente

    @Test
    void agregarRegistroConVeterinarioInexistente() {

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(
                        1L, 99L, registro));

        assertEquals("Veterinario no encontrado",
                excepcion.getMessage());

        verify(expedienteMedicoRepository, never())
                .save(any(ExpedienteMedico.class));
    }

    // TEST 4: Obtener registro existente

    @Test
    void obtenerRegistroPorIdCorrectamente() {

        when(expedienteMedicoRepository.findById(1L))
                .thenReturn(Optional.of(registro));

        Optional<ExpedienteMedico> resultado =
                expedienteMedicoService.obtenerRegistroPorId(1L);

        assertTrue(resultado.isPresent());
        assertEquals(registro, resultado.get());

        verify(expedienteMedicoRepository).findById(1L);
    }

    // TEST 5: Obtener registro inexistente

    @Test
    void obtenerRegistroInexistente() {

        when(expedienteMedicoRepository.findById(99L))
                .thenReturn(Optional.empty());

        Optional<ExpedienteMedico> resultado =
                expedienteMedicoService.obtenerRegistroPorId(99L);

        assertTrue(resultado.isEmpty());

        verify(expedienteMedicoRepository).findById(99L);
    }

    // TEST 6: Listar registros por mascota

    @Test
    void listarRegistrosPorMascotaCorrectamente() {

        registro.setMascota(mascota);

        when(expedienteMedicoRepository.findByMascotaId(1L))
                .thenReturn(List.of(registro));

        List<ExpedienteMedico> resultado =
                expedienteMedicoService
                        .listarRegistrosPorMascota(1L);

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(registro, resultado.get(0));
        assertEquals(mascota, resultado.get(0).getMascota());

        verify(expedienteMedicoRepository)
                .findByMascotaId(1L);
    }

    // TEST 7: Mascota sin registros medicos

    @Test
    void listarRegistrosPorMascotaSinResultados() {

        when(expedienteMedicoRepository.findByMascotaId(1L))
                .thenReturn(List.of());

        List<ExpedienteMedico> resultado =
                expedienteMedicoService
                        .listarRegistrosPorMascota(1L);

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());

        verify(expedienteMedicoRepository)
                .findByMascotaId(1L);
    }

    // TEST 8: Eliminar registro correctamente

    @Test
    void eliminarRegistroCorrectamente() {

        assertDoesNotThrow(
                () -> expedienteMedicoService
                        .eliminarRegistro(1L));

        verify(expedienteMedicoRepository, times(1))
                .deleteById(1L);
    }

    // TEST 9: Impedir diagnostico nulo

    @Test
    void impedirRegistroConDiagnosticoNulo() {

        registro.setDiagnostico(null);

        lenient().when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        lenient().when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(
                        1L, 2L, registro));

        assertEquals("El diagnostico es obligatorio",
                excepcion.getMessage());

        verify(expedienteMedicoRepository, never())
                .save(any(ExpedienteMedico.class));
    }

    // TEST 10: Impedir diagnostico vacio

    @Test
    void impedirRegistroConDiagnosticoVacio() {

        registro.setDiagnostico("   ");

        lenient().when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        lenient().when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(
                        1L, 2L, registro));

        assertEquals("El diagnostico es obligatorio",
                excepcion.getMessage());

        verify(expedienteMedicoRepository, never())
                .save(any(ExpedienteMedico.class));
    }

    // TEST 11: Impedir descripcion vacia

    @Test
    void impedirRegistroSinDescripcion() {

        registro.setDescripcion("");

        lenient().when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        lenient().when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(
                        1L, 2L, registro));

        assertEquals("La descripcion es obligatoria",
                excepcion.getMessage());

        verify(expedienteMedicoRepository, never())
                .save(any(ExpedienteMedico.class));
    }

    // TEST 12: Impedir tratamiento vacio

    @Test
    void impedirRegistroSinTratamiento() {

        registro.setTratamiento("");

        lenient().when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        lenient().when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(
                        1L, 2L, registro));

        assertEquals("El tratamiento es obligatorio",
                excepcion.getMessage());

        verify(expedienteMedicoRepository, never())
                .save(any(ExpedienteMedico.class));
    }

    // TEST 13: Impedir asignacion de usuario no veterinario

    @Test
    void impedirRegistroConUsuarioNoVeterinario() {

        veterinario.setRol(Rol.CLIENTE);

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(
                        1L, 2L, registro));

        assertEquals(
                "El usuario seleccionado no es veterinario",
                excepcion.getMessage());

        verify(expedienteMedicoRepository, never())
                .save(any(ExpedienteMedico.class));
    }
}
