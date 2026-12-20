package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.NotificacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Respuestas y enlaces HATEOAS del controlador de notificaciones (la autorización se prueba en AutorizacionPorRolTest). */
@ExtendWith(MockitoExtension.class)
class NotificacionControllerTest {

    @Mock
    private NotificacionService notificacionService;

    @InjectMocks
    private NotificacionController notificacionController;

    private MockMvc mockMvc;
    private Notificacion notificacion;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(notificacionController).build();
        notificacion = Notificacion.builder().id(5L).mensaje("Vacuna pendiente").tipo("Recordatorio")
                .leida(false).usuario(Usuario.builder().id(3L).build()).build();
    }

    @Test
    void enviarNotificacionDevuelve201ConLocationYEnlaces() throws Exception {
        when(notificacionService.enviarNotificacion(eq(3L), any(Notificacion.class))).thenReturn(notificacion);

        mockMvc.perform(post("/api/notificaciones/usuario/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mensaje\":\"Vacuna pendiente\",\"tipo\":\"Recordatorio\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/notificaciones/5"))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.links[0].rel").value("self"))
                .andExpect(jsonPath("$.links[0].href").value("http://localhost/api/notificaciones/5"))
                .andExpect(jsonPath("$.links[1].rel").value("usuario"));
    }

    @Test
    void obtenerNotificacionExistenteDevuelve200() throws Exception {
        when(notificacionService.obtenerNotificacionPorId(5L)).thenReturn(Optional.of(notificacion));

        mockMvc.perform(get("/api/notificaciones/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Vacuna pendiente"));
    }

    @Test
    void obtenerNotificacionInexistenteDevuelve404() throws Exception {
        when(notificacionService.obtenerNotificacionPorId(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/notificaciones/99")).andExpect(status().isNotFound());
    }

    @Test
    void listarNotificacionesDelUsuarioDevuelveLaColeccion() throws Exception {
        when(notificacionService.listarNotificacionesPorUsuario(3L)).thenReturn(List.of(notificacion));

        mockMvc.perform(get("/api/notificaciones/usuario/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(5));
    }

    @Test
    void listarNoLeidasDevuelveLaColeccion() throws Exception {
        when(notificacionService.listarNotificacionesNoLeidas(3L)).thenReturn(List.of(notificacion));

        mockMvc.perform(get("/api/notificaciones/usuario/3/no-leidas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].leida").value(false));
    }

    @Test
    void marcarComoLeidaDevuelve204() throws Exception {
        mockMvc.perform(put("/api/notificaciones/5/leida")).andExpect(status().isNoContent());

        verify(notificacionService).marcarComoLeida(5L);
    }

    @Test
    void eliminarNotificacionDevuelve204() throws Exception {
        mockMvc.perform(delete("/api/notificaciones/5")).andExpect(status().isNoContent());

        verify(notificacionService).eliminarNotificacion(5L);
    }
}
