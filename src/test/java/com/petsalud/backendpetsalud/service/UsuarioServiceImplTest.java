package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import com.petsalud.backendpetsalud.entity.Rol;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Spy
    private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @InjectMocks
    private UsuarioServiceImpl usuarioService;

    @Test
    void registraUsuarioConLaContrasenaCodificada() {
        String email = "cliente@example.test";
        String contrasenaOriginal = "ClaveDePrueba123";
        Usuario usuario = Usuario.builder()
                .email(email)
                .password(contrasenaOriginal)
                .build();

        when(usuarioRepository.findByEmail(email)).thenReturn(Optional.empty());

        usuarioService.registrarUsuario(usuario);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertEquals(Rol.CLIENTE, captor.getValue().getRol());
        String contrasenaGuardada = captor.getValue().getPassword();

        assertNotEquals(contrasenaOriginal, contrasenaGuardada);
        assertTrue(passwordEncoder.matches(contrasenaOriginal, contrasenaGuardada));
    }

    @Test
    void recibeLaContrasenaEnElJsonPeroLaOmiteEnLaRespuesta() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String entrada = """
                {"email":"cliente@example.test","password":"ClaveDePrueba123"}
                """;

        Usuario usuario = mapper.readValue(entrada, Usuario.class);
        assertEquals("ClaveDePrueba123", usuario.getPassword());

        var respuesta = mapper.readTree(mapper.writeValueAsString(usuario));
        assertEquals("cliente@example.test", respuesta.get("email").asText());
        assertFalse(respuesta.has("password"));
    }
}