package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExpedienteMedicoController.class)
@Import({SecurityConfig.class, UsuarioDetailsService.class})
class ExpedienteMedicoAutenticacionTest {

    private static final String EMAIL = "veterinario@example.test";
    private static final String CONTRASENA = "ClaveDePrueba123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private UsuarioRepository usuarioRepository;

    @MockBean
    private ExpedienteMedicoService expedienteMedicoService;

    @BeforeEach
    void preparaVeterinarioRegistrado() {
        Usuario veterinario = Usuario.builder()
                .id(1L)
                .email(EMAIL)
                .password(passwordEncoder.encode(CONTRASENA))
                .rol(Rol.VETERINARIO)
                .build();

        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(veterinario));
    }

    @Test
    void aceptaCredencialesValidas() throws Exception {
        when(expedienteMedicoService.obtenerRegistroPorId(1L))
                .thenReturn(Optional.of(ExpedienteMedico.builder().id(1L).build()));

        mvc.perform(get("/api/expedientes/1").with(httpBasic(EMAIL, CONTRASENA)))
                .andExpect(status().isOk());

        verify(expedienteMedicoService).obtenerRegistroPorId(1L);
    }

    @Test
    void rechazaUnaContrasenaIncorrecta() throws Exception {
        mvc.perform(get("/api/expedientes/1").with(httpBasic(EMAIL, "ClaveIncorrecta")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(expedienteMedicoService);
    }
}