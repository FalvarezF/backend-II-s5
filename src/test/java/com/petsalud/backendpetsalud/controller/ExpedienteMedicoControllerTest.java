package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpedienteMedicoController.class)
@Import(SecurityConfig.class)
class ExpedienteMedicoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private ExpedienteMedicoService expedienteMedicoService;

    @MockBean
    private UsuarioDetailsService usuarioDetailsService;

    @Test
    @WithMockUser(authorities = "VETERINARIO")
    void permiteLaConsultaAlVeterinario() throws Exception {
        when(expedienteMedicoService.obtenerRegistroPorId(1L))
                .thenReturn(Optional.of(ExpedienteMedico.builder().id(1L).build()));

        mvc.perform(get("/api/expedientes/1"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "ADMIN")
    void permiteLaConsultaAlAdministrador() throws Exception {
        when(expedienteMedicoService.obtenerRegistroPorId(1L))
                .thenReturn(Optional.of(ExpedienteMedico.builder().id(1L).build()));

        mvc.perform(get("/api/expedientes/1"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "CLIENTE")
    void deniegaLaConsultaAlCliente() throws Exception {
        mvc.perform(get("/api/expedientes/1"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(expedienteMedicoService);
    }

    @Test
    void exigeAutenticacionParaConsultar() throws Exception {
        mvc.perform(get("/api/expedientes/1"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(expedienteMedicoService);
    }
}