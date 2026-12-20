package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.exception.MascotaDuplicadaException;
import com.petsalud.backendpetsalud.service.MascotaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MascotaControllerTest {

    @Mock
    private MascotaService mascotaService;

    @InjectMocks
    private MascotaController mascotaController;

    private MockMvc mockMvc;

    @BeforeEach
    void configurarMockMvc() {
        mockMvc = MockMvcBuilders.standaloneSetup(mascotaController)
                .setControllerAdvice(new MascotaExceptionHandler())
                .build();
    }

    @Test
    void registrarMascotaDevuelveLaMascotaRegistrada() throws Exception {
        Mascota registrada = Mascota.builder()
                .id(10L)
                .nombre("Luna")
                .especie("Canina")
                .build();
        when(mascotaService.registrarMascota(any(Mascota.class), eq(1L))).thenReturn(registrada);

        mockMvc.perform(post("/api/mascotas/propietario/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Luna\",\"especie\":\"Canina\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/mascotas/10"))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.nombre").value("Luna"))
                .andExpect(jsonPath("$.especie").value("Canina"))
                .andExpect(jsonPath("$.links[0].rel").value("self"))
                .andExpect(jsonPath("$.links[0].href").value("http://localhost/api/mascotas/10"));

        ArgumentCaptor<Mascota> captor = ArgumentCaptor.forClass(Mascota.class);
        verify(mascotaService).registrarMascota(captor.capture(), eq(1L));
        assertEquals("Luna", captor.getValue().getNombre());
        assertEquals("Canina", captor.getValue().getEspecie());
    }

    @Test
    void registrarMascotaConJsonInvalidoDevuelve400YSinInvocarElServicio() throws Exception {
        mockMvc.perform(post("/api/mascotas/propietario/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(mascotaService);
    }

    @Test
    void registrarMicrochipDuplicadoDevuelve409ConDetalle() throws Exception {
        when(mascotaService.registrarMascota(any(Mascota.class), eq(1L)))
                .thenThrow(new MascotaDuplicadaException(
                        "Ya existe una mascota con ese microchip"
                ));

        mockMvc.perform(post("/api/mascotas/propietario/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Luna\",\"microchip\":\"0123456789\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(
                        "Ya existe una mascota con ese microchip"
                ));
    }

    @Test
    void conflictoDeUnicidadEnBaseDeDatosDevuelve409() throws Exception {
        when(mascotaService.registrarMascota(any(Mascota.class), eq(1L)))
                .thenThrow(new DataIntegrityViolationException("unique microchip"));

        mockMvc.perform(post("/api/mascotas/propietario/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Luna\",\"microchip\":\"0123456789\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(
                        "El registro entra en conflicto con datos ya existentes."
                ));
    }

    @Test
    void obtenerMascotaExistenteDevuelveSusDatos() throws Exception {
        Mascota mascota = Mascota.builder()
                .id(10L)
                .nombre("Luna")
                .especie("Canina")
                .build();
        when(mascotaService.obtenerMascotaPorId(10L)).thenReturn(Optional.of(mascota));

        mockMvc.perform(get("/api/mascotas/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.nombre").value("Luna"))
                .andExpect(jsonPath("$.especie").value("Canina"))
                .andExpect(jsonPath("$.links[0].rel").value("self"))
                .andExpect(jsonPath("$.links[0].href").value("http://localhost/api/mascotas/10"));

        verify(mascotaService).obtenerMascotaPorId(10L);
    }

    @Test
    void obtenerMascotaInexistenteDevuelve404() throws Exception {
        when(mascotaService.obtenerMascotaPorId(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/mascotas/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(""));

        verify(mascotaService).obtenerMascotaPorId(99L);
    }

    @Test
    void actualizarMascotaExistenteDevuelveLosDatosActualizados() throws Exception {
        when(mascotaService.actualizarMascota(eq(10L), any(Mascota.class)))
                .thenAnswer(invocacion -> {
                    Mascota cambios = invocacion.getArgument(1);
                    cambios.setId(10L);
                    return cambios;
                });

        mockMvc.perform(put("/api/mascotas/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Luna\",\"especie\":\"Canina\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.nombre").value("Luna"))
                .andExpect(jsonPath("$.especie").value("Canina"));

        ArgumentCaptor<Mascota> captor = ArgumentCaptor.forClass(Mascota.class);
        verify(mascotaService).actualizarMascota(eq(10L), captor.capture());
        assertEquals("Luna", captor.getValue().getNombre());
        assertEquals("Canina", captor.getValue().getEspecie());
    }

    @Test
    void eliminarMascotaDevuelve204() throws Exception {
        mockMvc.perform(delete("/api/mascotas/10"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(mascotaService).eliminarMascota(10L);
    }

    @Test
    void listarMascotasDelPropietarioDevuelveLaLista() throws Exception {
        when(mascotaService.listarMascotasPorPropietario(1L)).thenReturn(List.of(
                Mascota.builder().id(10L).nombre("Luna").build(),
                Mascota.builder().id(11L).nombre("Simba").build()
        ));

        mockMvc.perform(get("/api/mascotas/propietario/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].nombre").value("Luna"))
                .andExpect(jsonPath("$.content[0].links[0].rel").value("self"))
                .andExpect(jsonPath("$.content[0].links[0].href").value("http://localhost/api/mascotas/10"))
                .andExpect(jsonPath("$.content[1].nombre").value("Simba"));

        verify(mascotaService).listarMascotasPorPropietario(1L);
    }

    @Test
    void listarMascotasSinResultadosDevuelveListaVacia() throws Exception {
        when(mascotaService.listarMascotasPorPropietario(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/mascotas/propietario/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.links[0].rel").value("self"))
                .andExpect(jsonPath("$.links[0].href").value("http://localhost/api/mascotas/propietario/1"));

        verify(mascotaService).listarMascotasPorPropietario(1L);
    }
}
