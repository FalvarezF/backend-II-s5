package com.petsalud.backendpetsalud.config;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Carga de datos de prueba: solo se ejecuta con SEED_PASSWORD definida y con la base vacía.
 * La clave se genera al azar en cada ejecución (no hay contraseñas escritas en el código).
 */
@ExtendWith(MockitoExtension.class)
class DataLoaderTest {

    @Mock private UsuarioRepository usuarios;
    @Mock private MascotaRepository mascotas;
    @Mock private CitaRepository citas;
    @Mock private ExpedienteMedicoRepository expedientes;
    @Mock private ProductoRepository productos;
    @Mock private VentaRepository ventas;
    @Mock private PasswordEncoder encoder;

    private CommandLineRunner cargador(String claveSemilla) {
        return new DataLoader().cargarDatos(usuarios, mascotas, citas, expedientes, productos, ventas,
                encoder, claveSemilla);
    }

    @Test
    void conClaveYBaseVaciaCargaLosDatosDePrueba() throws Exception {
        String clave = UUID.randomUUID().toString();
        when(usuarios.count()).thenReturn(0L);
        when(encoder.encode(clave)).thenReturn("hash");
        when(usuarios.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        when(mascotas.save(any(Mascota.class))).thenAnswer(i -> i.getArgument(0));
        when(productos.save(any(Producto.class))).thenAnswer(i -> i.getArgument(0));

        cargador(clave).run();

        ArgumentCaptor<Usuario> usuariosGuardados = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios, times(3)).save(usuariosGuardados.capture());
        List<Usuario> guardados = usuariosGuardados.getAllValues();
        assertEquals(List.of(Rol.ADMIN, Rol.VETERINARIO, Rol.CLIENTE),
                guardados.stream().map(Usuario::getRol).toList());
        guardados.forEach(u -> assertEquals("hash", u.getPassword()));

        verify(encoder, times(3)).encode(clave);
        verify(mascotas).save(any(Mascota.class));
        verify(citas, times(2)).save(any(Cita.class));
        verify(expedientes).save(any(ExpedienteMedico.class));
        verify(productos, times(2)).save(any(Producto.class));
        verify(ventas).save(any(Venta.class));
    }

    @Test
    void sinClaveNoCargaDatos() throws Exception {
        when(usuarios.count()).thenReturn(0L);

        cargador("").run();

        verify(usuarios, never()).save(any(Usuario.class));
        verifyNoInteractions(encoder, mascotas, citas, expedientes, productos, ventas);
    }

    @Test
    void conDatosExistentesNoVuelveACargar() throws Exception {
        when(usuarios.count()).thenReturn(5L);

        cargador(UUID.randomUUID().toString()).run();

        verify(usuarios, never()).save(any(Usuario.class));
        verifyNoInteractions(encoder, mascotas, citas, expedientes, productos, ventas);
    }
}
