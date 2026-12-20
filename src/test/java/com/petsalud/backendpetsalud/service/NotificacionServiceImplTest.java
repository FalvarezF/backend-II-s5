package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacionServiceImplTest {

    @Mock
    private NotificacionRepository notificacionRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private NotificacionServiceImpl servicio;

    @Test
    void enviarNotificacionLaAsociaAlUsuarioComoNoLeida() {
        Usuario usuario = Usuario.builder().id(3L).build();
        Notificacion notificacion = Notificacion.builder().mensaje("Vacuna pendiente").tipo("Recordatorio").build();
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(usuario));
        when(notificacionRepository.save(notificacion)).thenReturn(notificacion);

        Notificacion enviada = servicio.enviarNotificacion(3L, notificacion);

        assertSame(usuario, enviada.getUsuario());
        assertFalse(enviada.getLeida());
        assertNotNull(enviada.getFecha());
    }

    @Test
    void enviarNotificacionAUsuarioInexistenteLanzaExcepcion() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());
        Notificacion notificacion = new Notificacion();

        assertThrows(IllegalArgumentException.class, () -> servicio.enviarNotificacion(99L, notificacion));
        verify(notificacionRepository, never()).save(any());
    }

    @Test
    void consultasDelegaEnElRepositorio() {
        Notificacion notificacion = Notificacion.builder().id(1L).build();
        when(notificacionRepository.findById(1L)).thenReturn(Optional.of(notificacion));
        when(notificacionRepository.findByUsuarioId(3L)).thenReturn(List.of(notificacion));
        when(notificacionRepository.findByLeidaFalseAndUsuarioId(3L)).thenReturn(List.of());

        assertEquals(Optional.of(notificacion), servicio.obtenerNotificacionPorId(1L));
        assertEquals(1, servicio.listarNotificacionesPorUsuario(3L).size());
        assertTrue(servicio.listarNotificacionesNoLeidas(3L).isEmpty());
    }

    @Test
    void marcarComoLeidaActualizaLaNotificacion() {
        Notificacion notificacion = Notificacion.builder().id(1L).leida(false).build();
        when(notificacionRepository.findById(1L)).thenReturn(Optional.of(notificacion));

        servicio.marcarComoLeida(1L);

        assertTrue(notificacion.getLeida());
        verify(notificacionRepository).save(notificacion);
    }

    @Test
    void marcarComoLeidaInexistenteNoGuardaNada() {
        when(notificacionRepository.findById(9L)).thenReturn(Optional.empty());

        servicio.marcarComoLeida(9L);

        verify(notificacionRepository, never()).save(any());
    }

    @Test
    void eliminarNotificacionBorraPorId() {
        servicio.eliminarNotificacion(1L);

        verify(notificacionRepository).deleteById(1L);
    }
}
