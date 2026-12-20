package com.petsalud.backendpetsalud.security;

import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.RecompensaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * Reglas de pertenencia usadas en @PreAuthorize("@acceso....") de los controladores.
 * El rol se valida en SecurityConfig; aquí se valida que un CLIENTE acceda solo a sus
 * propios datos (perfil, mascotas, citas, compras, puntos y notificaciones), en línea con
 * la protección de datos personales del caso. ADMIN accede a todo; VETERINARIO, a los
 * datos clínicos (mascotas y citas).
 * Si el recurso no existe, se permite el paso al personal para que el controlador responda 404.
 */
@Component("acceso")
@Transactional(readOnly = true)
public class ControlAcceso {

    private final UsuarioRepository usuarios;
    private final MascotaRepository mascotas;
    private final CitaRepository citas;
    private final VentaRepository ventas;
    private final RecompensaRepository recompensas;
    private final NotificacionRepository notificaciones;

    public ControlAcceso(UsuarioRepository usuarios, MascotaRepository mascotas, CitaRepository citas,
                         VentaRepository ventas, RecompensaRepository recompensas,
                         NotificacionRepository notificaciones) {
        this.usuarios = usuarios;
        this.mascotas = mascotas;
        this.citas = citas;
        this.ventas = ventas;
        this.recompensas = recompensas;
        this.notificaciones = notificaciones;
    }

    /** ADMIN o el propio usuario (perfil, compras, puntos y notificaciones). */
    public boolean esAdminOMismoUsuario(Long usuarioId) {
        return tieneRol("ADMIN") || esUsuarioActual(usuarioId);
    }

    /** ADMIN, VETERINARIO o el propio usuario (mascotas de un propietario). */
    public boolean esPersonalOMismoUsuario(Long usuarioId) {
        return esPersonalClinico() || esUsuarioActual(usuarioId);
    }

    /** Personal clínico o el dueño de la mascota. */
    public boolean puedeAccederAMascota(Long mascotaId) {
        return esPersonalClinico() || mascotas.findById(mascotaId)
                .map(m -> m.getPropietario() != null && esUsuarioActual(m.getPropietario().getId()))
                .orElse(false);
    }

    /** Personal clínico o el dueño de la mascota de la cita. */
    public boolean puedeAccederACita(Long citaId) {
        return esPersonalClinico() || citas.findById(citaId)
                .map(c -> c.getMascota() != null && c.getMascota().getPropietario() != null
                        && esUsuarioActual(c.getMascota().getPropietario().getId()))
                .orElse(false);
    }

    /** ADMIN o el comprador. */
    public boolean puedeAccederAVenta(Long ventaId) {
        return tieneRol("ADMIN") || ventas.findById(ventaId)
                .map(v -> v.getUsuario() != null && esUsuarioActual(v.getUsuario().getId()))
                .orElse(false);
    }

    /** ADMIN o el dueño de los puntos. */
    public boolean puedeAccederARecompensa(Long recompensaId) {
        return tieneRol("ADMIN") || recompensas.findById(recompensaId)
                .map(r -> r.getUsuario() != null && esUsuarioActual(r.getUsuario().getId()))
                .orElse(false);
    }

    /** ADMIN o el destinatario de la notificación. */
    public boolean puedeAccederANotificacion(Long notificacionId) {
        return tieneRol("ADMIN") || notificaciones.findById(notificacionId)
                .map(n -> n.getUsuario() != null && esUsuarioActual(n.getUsuario().getId()))
                .orElse(false);
    }

    private boolean esPersonalClinico() {
        return tieneRol("ADMIN") || tieneRol("VETERINARIO");
    }

    private boolean tieneRol(String rol) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(rol::equals);
    }

    private boolean esUsuarioActual(Long usuarioId) {
        Long actual = idUsuarioActual();
        return actual != null && Objects.equals(actual, usuarioId);
    }

    private Long idUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return null;
        }
        if (auth.getPrincipal() instanceof UsuarioDetails detalles) {
            return detalles.getId();
        }
        return usuarios.findByEmail(auth.getName()).map(Usuario::getId).orElse(null);
    }
}
