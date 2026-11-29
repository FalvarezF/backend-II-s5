package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;


import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class ExpedienteMedicoServiceImplTest {

    @Mock
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ExpedienteMedicoServiceImpl expedienteMedicoService;

    @Test
    void guardaRegistroClinicoConMascotaYVeterinario() {
        Mascota mascota = Mascota.builder().id(1L).build();
        Usuario veterinario = Usuario.builder().id(2L).rol(Rol.VETERINARIO).build();
        ExpedienteMedico registro = ExpedienteMedico.builder()
                .descripcion("Control por irritacion de piel")
                .diagnostico("Dermatitis")
                .tratamiento("Tratamiento topico")
                .build();

        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(expedienteMedicoRepository.save(any(ExpedienteMedico.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        ExpedienteMedico resultado = expedienteMedicoService.agregarRegistro(1L, 2L, registro);

        ArgumentCaptor<ExpedienteMedico> captor = ArgumentCaptor.forClass(ExpedienteMedico.class);
        verify(expedienteMedicoRepository).save(captor.capture());
        ExpedienteMedico registroGuardado = captor.getValue();

        assertSame(registroGuardado, resultado);
        assertEquals("Control por irritacion de piel", registroGuardado.getDescripcion());
        assertEquals("Dermatitis", registroGuardado.getDiagnostico());
        assertEquals("Tratamiento topico", registroGuardado.getTratamiento());
        assertSame(mascota, registroGuardado.getMascota());
        assertSame(veterinario, registroGuardado.getVeterinario());
        assertNotNull(registroGuardado.getFecha());
    }

    @Test
    void rechazaRegistroCuandoLaMascotaNoExiste() {
        ExpedienteMedico registro = ExpedienteMedico.builder().build();
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(99L, 2L, registro));

        assertEquals("Mascota no encontrada", error.getMessage());
        verify(expedienteMedicoRepository, never()).save(any(ExpedienteMedico.class));

    
    }

    @Test
    void rechazaRegistroCuandoElVeterinarioNoExiste() {
        Mascota mascota = Mascota.builder().id(1L).build();
        ExpedienteMedico registro = ExpedienteMedico.builder().build();

        when(mascotaRepository.findById(1L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(1L, 99L, registro));

        assertEquals("Veterinario no encontrado", error.getMessage());
        verify(expedienteMedicoRepository, never()).save(any(ExpedienteMedico.class));
    }

    @Test
    void obtieneRegistroPorIdCuandoExiste() {
        ExpedienteMedico registro = ExpedienteMedico.builder().id(10L).build();
        when(expedienteMedicoRepository.findById(10L)).thenReturn(Optional.of(registro));

        Optional<ExpedienteMedico> resultado = expedienteMedicoService.obtenerRegistroPorId(10L);

        assertSame(registro, resultado.orElseThrow());
        verify(expedienteMedicoRepository).findById(10L);
    }

    @Test
    void devuelveOptionalVacioCuandoElRegistroNoExiste() {
        when(expedienteMedicoRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<ExpedienteMedico> resultado = expedienteMedicoService.obtenerRegistroPorId(99L);

        assertEquals(Optional.empty(), resultado);
        verify(expedienteMedicoRepository).findById(99L);
    }

    @Test
    void listaLosRegistrosDeLaMascotaSolicitada() {
        Mascota mascota = Mascota.builder().id(1L).build();
        ExpedienteMedico primerRegistro = ExpedienteMedico.builder().id(10L).mascota(mascota).build();
        ExpedienteMedico segundoRegistro = ExpedienteMedico.builder().id(11L).mascota(mascota).build();

        when(expedienteMedicoRepository.findByMascotaId(1L))
                .thenReturn(List.of(primerRegistro, segundoRegistro));

        List<ExpedienteMedico> resultado = expedienteMedicoService.listarRegistrosPorMascota(1L);

        assertEquals(2, resultado.size());
        assertSame(primerRegistro, resultado.get(0));
        assertSame(segundoRegistro, resultado.get(1));
        verify(expedienteMedicoRepository).findByMascotaId(1L);
    }

    @Test
    void devuelveListaVaciaCuandoLaMascotaNoTieneRegistros() {
        when(expedienteMedicoRepository.findByMascotaId(1L)).thenReturn(List.of());

        List<ExpedienteMedico> resultado = expedienteMedicoService.listarRegistrosPorMascota(1L);

        assertEquals(List.of(), resultado);
        verify(expedienteMedicoRepository).findByMascotaId(1L);
    }

    @Test
    void solicitaEliminarElRegistroPorSuId() {
        expedienteMedicoService.eliminarRegistro(10L);

        verify(expedienteMedicoRepository).deleteById(10L);
    }
}