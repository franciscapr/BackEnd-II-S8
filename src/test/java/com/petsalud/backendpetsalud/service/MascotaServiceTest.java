
package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;

import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MascotaServiceTest {

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private MascotaServiceImpl mascotaService;

    private Mascota mascota;
    private Usuario propietario;

    @BeforeEach
    void preparar() {

        // Preparar propietario valido

        propietario = new Usuario();
        propietario.setId(1L);
        propietario.setNombre("Ana");
        propietario.setEmail("ana@petsalud.cl");
        propietario.setRol(Rol.CLIENTE);

        // Preparar mascota valida

        mascota = new Mascota();
        mascota.setId(1L);
        mascota.setNombre("Nala");
        mascota.setEspecie("Canino");
        mascota.setRaza("Mestiza");
        mascota.setFechaNacimiento(
                LocalDate.of(2025, 7, 15));
        mascota.setSexo("Hembra");

        mascota.setCitas(List.of());
        mascota.setExpedientesMedicos(List.of());
    }

    // TEST 1: Registrar mascota correctamente

    @Test
    void registrarMascotaCorrectamente() {

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(propietario));

        when(mascotaRepository.save(any(Mascota.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        Mascota resultado =
                mascotaService.registrarMascota(mascota, 1L);

        assertNotNull(resultado);
        assertEquals("Nala", resultado.getNombre());
        assertEquals("Canino", resultado.getEspecie());
        assertEquals("Mestiza", resultado.getRaza());
        assertEquals("Hembra", resultado.getSexo());

        assertEquals(
                LocalDate.of(2025, 7, 15),
                resultado.getFechaNacimiento());

        assertSame(propietario, resultado.getPropietario());

        assertEquals(
                Rol.CLIENTE,
                resultado.getPropietario().getRol());

        verify(usuarioRepository).findById(1L);
        verify(mascotaRepository).save(mascota);
    }

    // TEST 2: Propietario inexistente

    @Test
    void registrarMascotaConPropietarioInexistente() {

        when(usuarioRepository.findById(99L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(
                        mascota, 99L));

        assertEquals("Propietario no encontrado",
                excepcion.getMessage());

        verify(mascotaRepository, never())
                .save(any(Mascota.class));
    }

    // TEST 3: Obtener mascota existente

    @Test
    void obtenerMascotaPorIdCorrectamente() {

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        Optional<Mascota> resultado =
                mascotaService.obtenerMascotaPorId(1L);

        assertTrue(resultado.isPresent());
        assertEquals(mascota, resultado.get());
        assertEquals("Nala", resultado.get().getNombre());

        verify(mascotaRepository).findById(1L);
    }

    // TEST 4: Obtener mascota inexistente

    @Test
    void obtenerMascotaInexistente() {

        when(mascotaRepository.findById(99L))
                .thenReturn(Optional.empty());

        Optional<Mascota> resultado =
                mascotaService.obtenerMascotaPorId(99L);

        assertTrue(resultado.isEmpty());

        verify(mascotaRepository).findById(99L);
    }

    // TEST 5: Actualizar mascota correctamente
    // conservando propietario y relaciones

    @Test
    void actualizarMascotaCorrectamente() {

        mascota.setPropietario(propietario);

        Cita cita = new Cita();
        cita.setMascota(mascota);

        ExpedienteMedico expediente =
                new ExpedienteMedico();

        expediente.setMascota(mascota);

        List<Cita> citasOriginales = List.of(cita);

        List<ExpedienteMedico> expedientesOriginales =
                List.of(expediente);

        mascota.setCitas(citasOriginales);
        mascota.setExpedientesMedicos(expedientesOriginales);

        // Preparar datos actualizados

        Mascota mascotaActualizada = new Mascota();

        mascotaActualizada.setNombre("Luna");
        mascotaActualizada.setEspecie("Felino");
        mascotaActualizada.setRaza("Siames");

        mascotaActualizada.setFechaNacimiento(
                LocalDate.of(2024, 5, 10));

        mascotaActualizada.setSexo("Hembra");

        // Simular intento de modificar el propietario

        Usuario otroPropietario = new Usuario();
        otroPropietario.setId(99L);
        otroPropietario.setRol(Rol.CLIENTE);

        mascotaActualizada.setPropietario(otroPropietario);

        // Simular intento de reemplazar relaciones

        mascotaActualizada.setCitas(List.of());
        mascotaActualizada.setExpedientesMedicos(List.of());

        when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        when(mascotaRepository.save(any(Mascota.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        Mascota resultado =
                mascotaService.actualizarMascota(
                        1L, mascotaActualizada);

        assertNotNull(resultado);
        assertEquals("Luna", resultado.getNombre());
        assertEquals("Felino", resultado.getEspecie());
        assertEquals("Siames", resultado.getRaza());
        assertEquals("Hembra", resultado.getSexo());

        assertEquals(
                LocalDate.of(2024, 5, 10),
                resultado.getFechaNacimiento());

        // Verificar que conserva su propietario

        assertSame(propietario, resultado.getPropietario());

        // Verificar que conserva sus citas

        assertSame(citasOriginales, resultado.getCitas());
        assertEquals(1, resultado.getCitas().size());

        // Verificar que conserva sus expedientes medicos

        assertSame(
                expedientesOriginales,
                resultado.getExpedientesMedicos());

        assertEquals(
                1, resultado.getExpedientesMedicos().size());

        // Verificar consistencia de relaciones

        assertSame(
                resultado,
                resultado.getCitas().get(0).getMascota());

        assertSame(
                resultado,
                resultado.getExpedientesMedicos()
                        .get(0).getMascota());

        verify(mascotaRepository).findById(1L);
        verify(mascotaRepository).save(mascota);
    }

    // TEST 6: Actualizar mascota inexistente

    @Test
    void actualizarMascotaInexistente() {

        when(mascotaRepository.findById(99L))
                .thenReturn(Optional.empty());

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> mascotaService.actualizarMascota(
                        99L, mascota));

        assertEquals("Mascota no encontrada",
                excepcion.getMessage());

        verify(mascotaRepository, never())
                .save(any(Mascota.class));
    }

    // TEST 7: Eliminar mascota sin registros asociados

    @Test
    void eliminarMascotaCorrectamente() {

        lenient().when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        assertDoesNotThrow(
                () -> mascotaService.eliminarMascota(1L));

        verify(mascotaRepository, times(1))
                .deleteById(1L);
    }

    // TEST 8: Listar mascotas por propietario

    @Test
    void listarMascotasPorPropietarioCorrectamente() {

        mascota.setPropietario(propietario);

        when(mascotaRepository.findByPropietarioId(1L))
                .thenReturn(List.of(mascota));

        List<Mascota> resultado =
                mascotaService.listarMascotasPorPropietario(1L);

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(mascota, resultado.get(0));

        assertSame(
                propietario,
                resultado.get(0).getPropietario());

        verify(mascotaRepository)
                .findByPropietarioId(1L);
    }

    // TEST 9: Propietario sin mascotas

    @Test
    void listarMascotasPorPropietarioSinResultados() {

        when(mascotaRepository.findByPropietarioId(1L))
                .thenReturn(List.of());

        List<Mascota> resultado =
                mascotaService.listarMascotasPorPropietario(1L);

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());

        verify(mascotaRepository)
                .findByPropietarioId(1L);
    }

    // TEST 10: Impedir registro sin nombre

    @Test
    void impedirRegistroSinNombre() {

        mascota.setNombre("   ");

        lenient().when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(propietario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(
                        mascota, 1L));

        assertEquals(
                "El nombre de la mascota es obligatorio",
                excepcion.getMessage());

        verify(mascotaRepository, never())
                .save(any(Mascota.class));
    }

    // TEST 11: Impedir registro sin especie

    @Test
    void impedirRegistroSinEspecie() {

        mascota.setEspecie(null);

        lenient().when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(propietario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(
                        mascota, 1L));

        assertEquals(
                "La especie de la mascota es obligatoria",
                excepcion.getMessage());

        verify(mascotaRepository, never())
                .save(any(Mascota.class));
    }

    // TEST 12: Impedir fecha de nacimiento futura

    @Test
    void impedirRegistroConFechaNacimientoFutura() {

        mascota.setFechaNacimiento(
                LocalDate.now().plusDays(1));

        lenient().when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(propietario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(
                        mascota, 1L));

        assertEquals(
                "La fecha de nacimiento no puede ser futura",
                excepcion.getMessage());

        verify(mascotaRepository, never())
                .save(any(Mascota.class));
    }

    // TEST 13: Impedir propietario con rol incorrecto

    @Test
    void impedirRegistroConPropietarioNoCliente() {

        propietario.setRol(Rol.VETERINARIO);

        when(usuarioRepository.findById(1L))
                .thenReturn(Optional.of(propietario));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(
                        mascota, 1L));

        assertEquals(
                "El propietario debe tener rol CLIENTE",
                excepcion.getMessage());

        verify(mascotaRepository, never())
                .save(any(Mascota.class));
    }

    // TEST 14: Impedir actualizacion con datos invalidos

    @Test
    void impedirActualizacionConDatosInvalidos() {

        Mascota mascotaActualizada = new Mascota();

        mascotaActualizada.setNombre("Luna");
        mascotaActualizada.setEspecie("");
        mascotaActualizada.setRaza("Mestiza");

        mascotaActualizada.setFechaNacimiento(
                LocalDate.of(2025, 7, 15));

        mascotaActualizada.setSexo("Hembra");

        lenient().when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        lenient().when(
                mascotaRepository.save(any(Mascota.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> mascotaService.actualizarMascota(
                        1L, mascotaActualizada));

        assertEquals(
                "La especie de la mascota es obligatoria",
                excepcion.getMessage());

        // Comprobar que conserva sus datos originales

        assertAll(
                () -> assertEquals(
                        "Nala", mascota.getNombre()),

                () -> assertEquals(
                        "Canino", mascota.getEspecie()),

                () -> verify(mascotaRepository, never())
                        .save(any(Mascota.class))
        );
    }

    // TEST 15: Impedir eliminacion con citas asociadas

    @Test
    void impedirEliminacionDeMascotaConCitas() {

        Cita cita = new Cita();
        cita.setMascota(mascota);
        cita.setEstado("Agendada");

        mascota.setCitas(List.of(cita));

        lenient().when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> mascotaService.eliminarMascota(1L));

        assertEquals(
                "No se puede eliminar una mascota con citas asociadas",
                excepcion.getMessage());

        verify(mascotaRepository, never())
                .deleteById(1L);
    }

    // TEST 16: Impedir eliminacion con expedientes medicos

    @Test
    void impedirEliminacionDeMascotaConExpedientesMedicos() {

        ExpedienteMedico expediente =
                new ExpedienteMedico();

        expediente.setMascota(mascota);
        expediente.setDiagnostico("Paciente saludable");

        mascota.setExpedientesMedicos(
                List.of(expediente));

        lenient().when(mascotaRepository.findById(1L))
                .thenReturn(Optional.of(mascota));

        IllegalArgumentException excepcion = assertThrows(
                IllegalArgumentException.class,
                () -> mascotaService.eliminarMascota(1L));

        assertEquals(
                "No se puede eliminar una mascota con expedientes medicos asociados",
                excepcion.getMessage());

        verify(mascotaRepository, never())
                .deleteById(1L);
    }
}
