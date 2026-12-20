package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Reglas de pertenencia (Ley 19.628): ADMIN accede a todo, VETERINARIO a los datos clínicos
 * y CLIENTE solo a sus propios datos. Prueba unitaria sin levantar Spring.
 */
@ExtendWith(MockitoExtension.class)
class ControlAccesoTest {

    private static final Long CLIENTE_ID = 3L;
    private static final Long OTRO_ID = 4L;

    @Mock private UsuarioRepository usuarios;
    @Mock private MascotaRepository mascotas;
    @Mock private CitaRepository citas;
    @Mock private VentaRepository ventas;
    @Mock private RecompensaRepository recompensas;
    @Mock private NotificacionRepository notificaciones;

    @InjectMocks
    private ControlAcceso acceso;

    @AfterEach
    void limpiarSesion() {
        SecurityContextHolder.clearContext();
    }

    // ---------- Roles ----------

    @Test
    void elAdminAccedeATodoSinConsultarLaBase() {
        autenticar(1L, Rol.ADMIN);

        assertTrue(acceso.esAdminOMismoUsuario(OTRO_ID));
        assertTrue(acceso.esPersonalOMismoUsuario(OTRO_ID));
        assertTrue(acceso.puedeAccederAMascota(10L));
        assertTrue(acceso.puedeAccederACita(20L));
        assertTrue(acceso.puedeAccederAVenta(30L));
        assertTrue(acceso.puedeAccederARecompensa(40L));
        assertTrue(acceso.puedeAccederANotificacion(50L));
        verifyNoInteractions(usuarios, mascotas, citas, ventas, recompensas, notificaciones);
    }

    @Test
    void elVeterinarioAccedeALoClinicoPeroNoAPerfilesNiCompras() {
        autenticar(2L, Rol.VETERINARIO);
        when(ventas.findById(30L)).thenReturn(Optional.of(venta(dueno(OTRO_ID))));

        assertTrue(acceso.esPersonalOMismoUsuario(OTRO_ID));
        assertTrue(acceso.puedeAccederAMascota(10L));
        assertTrue(acceso.puedeAccederACita(20L));
        assertFalse(acceso.esAdminOMismoUsuario(OTRO_ID));
        assertFalse(acceso.puedeAccederAVenta(30L));
    }

    // ---------- Cliente: datos propios ----------

    @Test
    void elClienteAccedeASusPropiosDatos() {
        autenticar(CLIENTE_ID, Rol.CLIENTE);
        Usuario yo = dueno(CLIENTE_ID);
        when(mascotas.findById(10L)).thenReturn(Optional.of(mascota(yo)));
        when(citas.findById(20L)).thenReturn(Optional.of(cita(mascota(yo))));
        when(ventas.findById(30L)).thenReturn(Optional.of(venta(yo)));
        when(recompensas.findById(40L)).thenReturn(Optional.of(recompensa(yo)));
        when(notificaciones.findById(50L)).thenReturn(Optional.of(notificacion(yo)));

        assertTrue(acceso.esAdminOMismoUsuario(CLIENTE_ID));
        assertTrue(acceso.esPersonalOMismoUsuario(CLIENTE_ID));
        assertTrue(acceso.puedeAccederAMascota(10L));
        assertTrue(acceso.puedeAccederACita(20L));
        assertTrue(acceso.puedeAccederAVenta(30L));
        assertTrue(acceso.puedeAccederARecompensa(40L));
        assertTrue(acceso.puedeAccederANotificacion(50L));
    }

    // ---------- Cliente: datos ajenos ----------

    @Test
    void elClienteNoAccedeADatosAjenos() {
        autenticar(CLIENTE_ID, Rol.CLIENTE);
        Usuario otro = dueno(OTRO_ID);
        when(mascotas.findById(10L)).thenReturn(Optional.of(mascota(otro)));
        when(citas.findById(20L)).thenReturn(Optional.of(cita(mascota(otro))));
        when(ventas.findById(30L)).thenReturn(Optional.of(venta(otro)));
        when(recompensas.findById(40L)).thenReturn(Optional.of(recompensa(otro)));
        when(notificaciones.findById(50L)).thenReturn(Optional.of(notificacion(otro)));

        assertFalse(acceso.esAdminOMismoUsuario(OTRO_ID));
        assertFalse(acceso.esPersonalOMismoUsuario(OTRO_ID));
        assertFalse(acceso.puedeAccederAMascota(10L));
        assertFalse(acceso.puedeAccederACita(20L));
        assertFalse(acceso.puedeAccederAVenta(30L));
        assertFalse(acceso.puedeAccederARecompensa(40L));
        assertFalse(acceso.puedeAccederANotificacion(50L));
    }

    @Test
    void unIdInexistenteSeNiegaAlCliente() {
        autenticar(CLIENTE_ID, Rol.CLIENTE);
        when(mascotas.findById(99L)).thenReturn(Optional.empty());
        when(citas.findById(99L)).thenReturn(Optional.empty());
        when(ventas.findById(99L)).thenReturn(Optional.empty());
        when(recompensas.findById(99L)).thenReturn(Optional.empty());
        when(notificaciones.findById(99L)).thenReturn(Optional.empty());

        assertFalse(acceso.puedeAccederAMascota(99L));
        assertFalse(acceso.puedeAccederACita(99L));
        assertFalse(acceso.puedeAccederAVenta(99L));
        assertFalse(acceso.puedeAccederARecompensa(99L));
        assertFalse(acceso.puedeAccederANotificacion(99L));
    }

    @Test
    void losRegistrosSinDuenoSeNieganSinErrores() {
        autenticar(CLIENTE_ID, Rol.CLIENTE);
        when(mascotas.findById(10L)).thenReturn(Optional.of(mascota(null)));
        when(citas.findById(20L)).thenReturn(Optional.of(cita(null)));
        when(citas.findById(21L)).thenReturn(Optional.of(cita(mascota(null))));
        when(ventas.findById(30L)).thenReturn(Optional.of(venta(null)));
        when(recompensas.findById(40L)).thenReturn(Optional.of(recompensa(null)));
        when(notificaciones.findById(50L)).thenReturn(Optional.of(notificacion(null)));

        assertFalse(acceso.puedeAccederAMascota(10L));
        assertFalse(acceso.puedeAccederACita(20L));
        assertFalse(acceso.puedeAccederACita(21L));
        assertFalse(acceso.puedeAccederAVenta(30L));
        assertFalse(acceso.puedeAccederARecompensa(40L));
        assertFalse(acceso.puedeAccederANotificacion(50L));
    }

    // ---------- Identificación del usuario ----------

    @Test
    void sinAutenticacionSeNiegaTodo() {
        assertFalse(acceso.esAdminOMismoUsuario(CLIENTE_ID));
        assertFalse(acceso.esPersonalOMismoUsuario(CLIENTE_ID));
    }

    @Test
    void siSoloSeConoceElEmailSeBuscaElUsuario() {
        autenticarPorEmail("cliente@petsalud.cl");
        when(usuarios.findByEmail("cliente@petsalud.cl")).thenReturn(Optional.of(dueno(CLIENTE_ID)));

        assertTrue(acceso.esAdminOMismoUsuario(CLIENTE_ID));
        assertFalse(acceso.esAdminOMismoUsuario(OTRO_ID));
    }

    @Test
    void unEmailDesconocidoSeNiega() {
        autenticarPorEmail("nadie@petsalud.cl");
        when(usuarios.findByEmail("nadie@petsalud.cl")).thenReturn(Optional.empty());

        assertFalse(acceso.esAdminOMismoUsuario(CLIENTE_ID));
    }

    // ---------- Utilidades ----------

    private void autenticar(Long id, Rol rol) {
        UsuarioDetails detalles = new UsuarioDetails(Usuario.builder().id(id).email("u" + id + "@petsalud.cl").rol(rol).build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(detalles, null, detalles.getAuthorities()));
    }

    private void autenticarPorEmail(String email) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                email, null, List.of(new SimpleGrantedAuthority(Rol.CLIENTE.name()))));
    }

    private Usuario dueno(Long id) {
        return Usuario.builder().id(id).build();
    }

    private Mascota mascota(Usuario propietario) {
        return Mascota.builder().id(10L).propietario(propietario).build();
    }

    private Cita cita(Mascota mascota) {
        return Cita.builder().id(20L).mascota(mascota).build();
    }

    private Venta venta(Usuario usuario) {
        return Venta.builder().id(30L).usuario(usuario).build();
    }

    private Recompensa recompensa(Usuario usuario) {
        return Recompensa.builder().id(40L).usuario(usuario).build();
    }

    private Notificacion notificacion(Usuario usuario) {
        return Notificacion.builder().id(50L).usuario(usuario).build();
    }
}
