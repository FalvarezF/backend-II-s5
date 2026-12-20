package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.security.JwtService;
import com.petsalud.backendpetsalud.security.SecurityConfig;
import com.petsalud.backendpetsalud.security.UsuarioDetails;
import com.petsalud.backendpetsalud.security.UsuarioDetailsService;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Base64;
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

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @Value("${jwt.secret}")
    private String secreto;

    @MockBean
    private UsuarioRepository usuarioRepository;

    @MockBean
    private ExpedienteMedicoService expedienteMedicoService;

    private Usuario veterinario;

    @BeforeEach
    void preparaVeterinarioRegistrado() {
        veterinario = Usuario.builder()
                .id(1L)
                .email(EMAIL)
                .password("no-se-usa-con-jwt")
                .rol(Rol.VETERINARIO)
                .build();

        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(veterinario));
    }

    @Test
    void aceptaUnTokenValido() throws Exception {
        when(expedienteMedicoService.obtenerRegistroPorId(1L))
                .thenReturn(Optional.of(ExpedienteMedico.builder().id(1L).build()));
        String token = jwtService.generarToken(new UsuarioDetails(veterinario));

        mvc.perform(get("/api/expedientes/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        verify(expedienteMedicoService).obtenerRegistroPorId(1L);
    }

    @Test
    void rechazaUnTokenMalFormado() throws Exception {
        mvc.perform(get("/api/expedientes/1").header(HttpHeaders.AUTHORIZATION, "Bearer token-falso"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(expedienteMedicoService);
    }

    @Test
    void rechazaUnTokenFirmadoConOtraClave() throws Exception {
        String otraClave = Base64.getEncoder().encodeToString(new byte[64]);
        String token = new JwtService(otraClave, 60_000).generarToken(new UsuarioDetails(veterinario));

        mvc.perform(get("/api/expedientes/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(expedienteMedicoService);
    }

    @Test
    void rechazaUnTokenExpirado() throws Exception {
        String token = new JwtService(secreto, -1_000).generarToken(new UsuarioDetails(veterinario));

        mvc.perform(get("/api/expedientes/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(expedienteMedicoService);
    }

    @Test
    void yaNoAceptaHttpBasic() throws Exception {
        mvc.perform(get("/api/expedientes/1").with(httpBasic(EMAIL, "cualquier-clave")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(expedienteMedicoService);
    }
}
