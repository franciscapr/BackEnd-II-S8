
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;

import com.petsalud.backendpetsalud.repository.CitaRepository;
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
class CitaServiceTest {

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private jakarta.persistence.EntityManager entityManager;

    @Mock
    private RecompensaService recompensaService;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CitaServiceImpl citaService;

    private Cita cita;
    private Mascota mascota;
    private Usuario veterinario;
    private LocalDateTime fecha;

    @BeforeEach
    void preparar() {

        mascota = new Mascota();

        veterinario = new Usuario();
        veterinario.setId(2L);
        veterinario.setNombre("Carlos");
        veterinario.setEmail("carlos@petsalud.cl");
        veterinario.setRol(Rol.VETERINARIO);

        fecha = LocalDateTime.now().plusDays(1);

        cita = Cita.builder()
                .mascota(mascota)
                .veterinario(veterinario)
                .fechaHora(fecha)
                .motivo("Control veterinario")
                .estado("Agendada")
                .build();
    }

    // TEST 1: Agendar cita correctamente

    @Test
    void agendarCitaCorrectamente() {

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        lenient().when(citaRepository.findByVeterinarioId(2L))
                .thenReturn(List.of());

        when(citaRepository.save(any(Cita.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Cita resultado = citaService.agendarCita(
                1L, 2L, fecha, "Control veterinario");

        assertNotNull(resultado);
        assertEquals("Agendada", resultado.getEstado());
        assertEquals("Control veterinario", resultado.getMotivo());
        assertEquals(fecha, resultado.getFechaHora());
        assertEquals(mascota, resultado.getMascota());
        assertEquals(veterinario, resultado.getVeterinario());

        verify(citaRepository, times(1))
                .save(any(Cita.class));
    }

    // TEST 2: Mascota inexistente

    @Test
    void agendarCitaConMascotaInexistente() {

        when(mascotaRepository.findById(99L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> citaService.agendarCita(
                        99L, 2L, fecha, "Control veterinario"));

        assertEquals("Mascota no encontrada",
                excepcion.getMessage());

        verifyNoInteractions(usuarioRepository);

        verify(citaRepository, never())
                .save(any(Cita.class));
    }

    // TEST 3: Veterinario inexistente

    @Test
    void agendarCitaConVeterinarioInexistente() {

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> citaService.agendarCita(
                        1L, 99L, fecha, "Control veterinario"));

        assertEquals("Veterinario no encontrado",
                excepcion.getMessage());

        verify(citaRepository, never())
                .save(any(Cita.class));
    }

    // TEST 4: Obtener cita existente

    @Test
    void obtenerCitaPorIdCorrectamente() {

        when(citaRepository.findById(1L))
                .thenReturn(Optional.of(cita));

        Optional<Cita> resultado =
                citaService.obtenerCitaPorId(1L);

        assertTrue(resultado.isPresent());
        assertEquals(cita, resultado.get());

        verify(citaRepository).findById(1L);
    }

    // TEST 5: Obtener cita inexistente

    @Test
    void obtenerCitaInexistente() {

        when(citaRepository.findById(99L))
                .thenReturn(Optional.empty());

        Optional<Cita> resultado =
                citaService.obtenerCitaPorId(99L);

        assertTrue(resultado.isEmpty());

        verify(citaRepository).findById(99L);
    }

    // TEST 6: Actualizar estado correctamente

    @Test
    void actualizarEstadoCitaCorrectamente() {

        when(citaRepository.findById(1L))
                .thenReturn(Optional.of(cita));

        when(citaRepository.save(any(Cita.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Cita resultado =
                citaService.actualizarEstadoCita(1L, "Completada");

        assertNotNull(resultado);
        assertEquals("Completada", resultado.getEstado());

        verify(citaRepository).save(cita);
    }

    // TEST 7: Actualizar cita inexistente

    @Test
    void actualizarEstadoCitaInexistente() {

        when(citaRepository.findById(99L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> citaService.actualizarEstadoCita(
                        99L, "Completada"));

        assertEquals("Cita no encontrada",
                excepcion.getMessage());

        verify(citaRepository, never())
                .save(any(Cita.class));
    }

    // TEST 8: Cancelar cita

    @Test
    void cancelarCitaCorrectamente() {

        assertDoesNotThrow(
                () -> citaService.cancelarCita(1L));

        verify(citaRepository, times(1))
                .deleteById(1L);
    }

    // TEST 9: Listar citas por mascota

    @Test
    void listarCitasPorMascotaCorrectamente() {

        when(citaRepository.findByMascotaId(1L))
                .thenReturn(List.of(cita));

        List<Cita> resultado =
                citaService.listarCitasPorMascota(1L);

        assertEquals(1, resultado.size());
        assertEquals(cita, resultado.get(0));

        verify(citaRepository).findByMascotaId(1L);
    }

    // TEST 10: Mascota sin citas

    @Test
    void listarCitasPorMascotaSinResultados() {

        when(citaRepository.findByMascotaId(1L))
                .thenReturn(List.of());

        List<Cita> resultado =
                citaService.listarCitasPorMascota(1L);

        assertTrue(resultado.isEmpty());

        verify(citaRepository).findByMascotaId(1L);
    }

    // TEST 11: Listar citas por veterinario

    @Test
    void listarCitasPorVeterinarioCorrectamente() {

        when(citaRepository.findByVeterinarioId(2L))
                .thenReturn(List.of(cita));

        List<Cita> resultado =
                citaService.listarCitasPorVeterinario(2L);

        assertEquals(1, resultado.size());
        assertEquals(cita, resultado.get(0));

        verify(citaRepository).findByVeterinarioId(2L);
    }

    // TEST 12: Veterinario sin citas

    @Test
    void listarCitasPorVeterinarioSinResultados() {

        when(citaRepository.findByVeterinarioId(2L))
                .thenReturn(List.of());

        List<Cita> resultado =
                citaService.listarCitasPorVeterinario(2L);

        assertTrue(resultado.isEmpty());

        verify(citaRepository).findByVeterinarioId(2L);
    }

    // TEST 13: Listar citas entre fechas

    @Test
    void listarCitasEntreFechasCorrectamente() {

        LocalDateTime inicio = fecha.minusDays(1);
        LocalDateTime fin = fecha.plusDays(1);

        when(citaRepository.findByFechaHoraBetween(inicio, fin))
                .thenReturn(List.of(cita));

        List<Cita> resultado =
                citaService.listarCitasEntreFechas(inicio, fin);

        assertEquals(1, resultado.size());
        assertEquals(cita, resultado.get(0));

        verify(citaRepository)
                .findByFechaHoraBetween(inicio, fin);
    }

    // TEST 14: Sin citas entre fechas

    @Test
    void listarCitasEntreFechasSinResultados() {

        LocalDateTime inicio = fecha.plusDays(5);
        LocalDateTime fin = fecha.plusDays(10);

        when(citaRepository.findByFechaHoraBetween(inicio, fin))
                .thenReturn(List.of());

        List<Cita> resultado =
                citaService.listarCitasEntreFechas(inicio, fin);

        assertTrue(resultado.isEmpty());

        verify(citaRepository)
                .findByFechaHoraBetween(inicio, fin);
    }

    // TEST 15: Impedir citas en fechas pasadas

    @Test
    void impedirCitaEnFechaPasada() {

        LocalDateTime fechaPasada =
                LocalDateTime.now().minusDays(1);

        lenient().when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        lenient().when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> citaService.agendarCita(
                        1L, 2L, fechaPasada,
                        "Control veterinario"));

        assertEquals(
                "La fecha de la cita debe ser futura",
                excepcion.getMessage());

        verify(citaRepository, never())
                .save(any(Cita.class));
    }

    // TEST 16: Impedir asignar un cliente como veterinario

    @Test
    void impedirCitaConUsuarioNoVeterinario() {

        veterinario.setRol(Rol.CLIENTE);

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> citaService.agendarCita(
                        1L, 2L, fecha,
                        "Control veterinario"));

        assertEquals(
                "El usuario seleccionado no es veterinario",
                excepcion.getMessage());

        verify(citaRepository, never())
                .save(any(Cita.class));
    }

    // TEST 17: Impedir citas duplicadas en el mismo horario

    @Test
    void impedirCitaConVeterinarioOcupado() {

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(usuarioRepository.findById(2L))
                .thenReturn(Optional.of(veterinario));

        lenient().when(citaRepository
                .findByVeterinarioId(2L))
                .thenReturn(List.of(cita));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> citaService.agendarCita(
                        1L, 2L, fecha,
                        "Nueva consulta veterinaria"));

        assertEquals(
                "El veterinario no tiene disponibilidad en ese horario",
                excepcion.getMessage());

        verify(citaRepository, never())
                .save(any(Cita.class));
    }

    // TEST 18: Impedir estados invalidos

    @Test
    void impedirActualizacionConEstadoInvalido() {

        lenient().when(citaRepository.findById(1L))
                .thenReturn(Optional.of(cita));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> citaService.actualizarEstadoCita(
                        1L, "EstadoInvalido"));

        assertEquals(
                "Estado de cita invalido",
                excepcion.getMessage());

        assertEquals("Agendada", cita.getEstado());

        verify(citaRepository, never())
                .save(any(Cita.class));
    }
}
