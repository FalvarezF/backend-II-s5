package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.exception.MascotaDuplicadaException;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MascotaServiceImplTest {

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private MascotaServiceImpl mascotaService;

    @Test
    void registraMascotaConElPropietarioSolicitado() {
        Usuario propietario = Usuario.builder().id(1L).rol(Rol.CLIENTE).build();
        Mascota mascota = Mascota.builder()
                .nombre("Luna")
                .especie("Canina")
                .microchip(" 0123456789 ")
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(propietario));
        when(mascotaRepository.existsByMicrochip("0123456789")).thenReturn(false);
        when(mascotaRepository.save(any(Mascota.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Mascota resultado = mascotaService.registrarMascota(mascota, 1L);

        ArgumentCaptor<Mascota> captor = ArgumentCaptor.forClass(Mascota.class);
        verify(mascotaRepository).save(captor.capture());
        Mascota guardada = captor.getValue();

        assertSame(propietario, guardada.getPropietario());
        assertEquals("Luna", guardada.getNombre());
        assertEquals("Canina", guardada.getEspecie());
        assertEquals("0123456789", guardada.getMicrochip());
        assertSame(guardada, resultado);
    }

    @Test
    void rechazaElRegistroCuandoElMicrochipYaEstaRegistrado() {
        Usuario propietario = Usuario.builder().id(1L).rol(Rol.CLIENTE).build();
        Mascota mascota = Mascota.builder().nombre("Luna").microchip("0123456789").build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(propietario));
        when(mascotaRepository.existsByMicrochip("0123456789")).thenReturn(true);

        MascotaDuplicadaException error = assertThrows(
                MascotaDuplicadaException.class,
                () -> mascotaService.registrarMascota(mascota, 1L)
        );

        assertEquals("Ya existe una mascota con ese microchip", error.getMessage());
        verify(mascotaRepository, never()).save(any(Mascota.class));
    }

    @Test
    void permiteRegistrarMascotaSinMicrochipYNormalizaElValorVacio() {
        Usuario propietario = Usuario.builder().id(1L).rol(Rol.CLIENTE).build();
        Mascota mascota = Mascota.builder().nombre("Luna").microchip("  ").build();
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(propietario));
        when(mascotaRepository.save(any(Mascota.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Mascota resultado = mascotaService.registrarMascota(mascota, 1L);

        assertNull(resultado.getMicrochip());
        verify(mascotaRepository, never()).existsByMicrochip(any());
        verify(mascotaRepository).save(mascota);
    }

    @Test
    void rechazaElRegistroCuandoElPropietarioNoExiste() {
        Mascota mascota = Mascota.builder().nombre("Luna").build();
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(mascota, 99L));

        assertEquals("Propietario no encontrado", error.getMessage());
        verify(mascotaRepository, never()).save(any(Mascota.class));
    }

    @Test
    void actualizaElPerfilYConservaLasRelacionesDeLaMascota() {
        Usuario propietario = Usuario.builder().id(1L).rol(Rol.CLIENTE).build();
        Mascota mascota = Mascota.builder().id(10L).propietario(propietario).build();
        Cita cita = Cita.builder().id(20L).mascota(mascota).build();
        ExpedienteMedico ficha = ExpedienteMedico.builder().id(30L).mascota(mascota).build();
        mascota.setCitas(List.of(cita));
        mascota.setExpedientesMedicos(List.of(ficha));

        LocalDate fechaNacimiento = LocalDate.of(2022, 5, 10);
        Mascota cambios = Mascota.builder()
                .nombre("Luna")
                .especie("Canina")
                .microchip(" 0123456789 ")
                .raza("Mestiza")
                .fechaNacimiento(fechaNacimiento)
                .sexo("Hembra")
                .build();

        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(mascotaRepository.existsByMicrochipAndIdNot("0123456789", 10L)).thenReturn(false);
        when(mascotaRepository.save(any(Mascota.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Mascota resultado = mascotaService.actualizarMascota(10L, cambios);

        verify(mascotaRepository).save(mascota);
        assertSame(mascota, resultado);
        assertEquals("Luna", resultado.getNombre());
        assertEquals("Canina", resultado.getEspecie());
        assertEquals("0123456789", resultado.getMicrochip());
        assertEquals("Mestiza", resultado.getRaza());
        assertEquals(fechaNacimiento, resultado.getFechaNacimiento());
        assertEquals("Hembra", resultado.getSexo());
        assertSame(propietario, resultado.getPropietario());
        assertEquals(List.of(cita), resultado.getCitas());
        assertEquals(List.of(ficha), resultado.getExpedientesMedicos());
        assertSame(resultado, cita.getMascota());
        assertSame(resultado, ficha.getMascota());
    }

    @Test
    void rechazaLaActualizacionCuandoOtraMascotaYaTieneElMicrochip() {
        Mascota mascota = Mascota.builder().id(10L).microchip("111").build();
        Mascota cambios = Mascota.builder().microchip("222").build();
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(mascotaRepository.existsByMicrochipAndIdNot("222", 10L)).thenReturn(true);

        MascotaDuplicadaException error = assertThrows(
                MascotaDuplicadaException.class,
                () -> mascotaService.actualizarMascota(10L, cambios)
        );

        assertEquals("Ya existe una mascota con ese microchip", error.getMessage());
        assertEquals("111", mascota.getMicrochip());
        verify(mascotaRepository, never()).save(any(Mascota.class));
    }

    @Test
    void rechazaLaActualizacionCuandoLaMascotaNoExiste() {
        Mascota cambios = Mascota.builder().nombre("Luna").build();
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> mascotaService.actualizarMascota(99L, cambios));

        assertEquals("Mascota no encontrada", error.getMessage());
        verify(mascotaRepository, never()).save(any(Mascota.class));
    }

    @Test
    void obtieneLaMascotaPorIdCuandoExiste() {
        Mascota mascota = Mascota.builder().id(10L).nombre("Luna").build();
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));

        Optional<Mascota> resultado = mascotaService.obtenerMascotaPorId(10L);

        assertSame(mascota, resultado.orElseThrow());
        verify(mascotaRepository).findById(10L);
    }

    @Test
    void devuelveOptionalVacioCuandoLaMascotaNoExiste() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals(Optional.empty(), mascotaService.obtenerMascotaPorId(99L));
        verify(mascotaRepository).findById(99L);
    }

    @Test
    void listaLasMascotasDelPropietarioSolicitado() {
        Usuario propietario = Usuario.builder().id(1L).rol(Rol.CLIENTE).build();
        Mascota luna = Mascota.builder().id(10L).nombre("Luna").propietario(propietario).build();
        Mascota simba = Mascota.builder().id(11L).nombre("Simba").propietario(propietario).build();
        when(mascotaRepository.findByPropietarioId(1L)).thenReturn(List.of(luna, simba));

        List<Mascota> resultado = mascotaService.listarMascotasPorPropietario(1L);

        assertEquals(List.of(luna, simba), resultado);
        verify(mascotaRepository).findByPropietarioId(1L);
    }

    @Test
    void devuelveListaVaciaCuandoElPropietarioNoTieneMascotas() {
        when(mascotaRepository.findByPropietarioId(2L)).thenReturn(List.of());

        assertEquals(List.of(), mascotaService.listarMascotasPorPropietario(2L));
        verify(mascotaRepository).findByPropietarioId(2L);
    }

    @Test
    void solicitaEliminarLaMascotaPorSuId() {
        mascotaService.eliminarMascota(10L);

        verify(mascotaRepository).deleteById(10L);
    }
}