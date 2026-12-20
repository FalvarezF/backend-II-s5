package com.petsalud.backendpetsalud.config;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Datos de prueba para Swagger UI y Postman (H2 en memoria se vacía al reiniciar). */
@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner cargarDatos(UsuarioRepository usuarios, MascotaRepository mascotas,
                                  CitaRepository citas, ExpedienteMedicoRepository expedientes,
                                  ProductoRepository productos, VentaRepository ventas,
                                  PasswordEncoder encoder) {
        return args -> {
            if (usuarios.count() > 0) return;

            Usuario admin = usuarios.save(Usuario.builder().email("admin@petsalud.cl")
                    .password(encoder.encode("-Mz!AaSnY8s8FDBqns")).nombre("Ana").apellido("Admin").rol(Rol.ADMIN).build());
            Usuario vet = usuarios.save(Usuario.builder().email("vet@petsalud.cl")
                    .password(encoder.encode("!#b7OAWsKtvRs?18Hd")).nombre("Víctor").apellido("Veterinario").rol(Rol.VETERINARIO).build());
            Usuario cliente = usuarios.save(Usuario.builder().email("cliente@petsalud.cl")
                    .password(encoder.encode("r6geCVadw@aS4ij7+Z")).nombre("Carla").apellido("Cliente").rol(Rol.CLIENTE).build());

            Mascota luna = mascotas.save(Mascota.builder().nombre("Luna").especie("Canina")
                    .raza("Mestiza").sexo("Hembra").propietario(cliente).build());

            citas.save(Cita.builder().mascota(luna).veterinario(vet).estado("Agendada")
                    .motivo("Control anual").fechaHora(LocalDateTime.now().plusDays(7).withNano(0)).build());
            citas.save(Cita.builder().mascota(luna).veterinario(vet).estado("Completada")
                    .motivo("Vacuna").fechaHora(LocalDateTime.now().minusDays(30).withNano(0)).build());

            expedientes.save(ExpedienteMedico.builder().mascota(luna).veterinario(vet)
                    .fecha(LocalDateTime.now().minusDays(30).withNano(0)).descripcion("Vacunación")
                    .diagnostico("Sana").tratamiento("Vacuna séxtuple").build());

            Producto alimento = productos.save(Producto.builder().nombre("Alimento perro 10 kg")
                    .descripcion("Adulto").precio(new BigDecimal("24990")).stock(20).categoria("Alimentos").build());
            productos.save(Producto.builder().nombre("Collar").descripcion("Talla M")
                    .precio(new BigDecimal("6990")).stock(3).categoria("Accesorios").build());

            ventas.save(Venta.builder().usuario(cliente).productos(List.of(alimento))
                    .fecha(LocalDateTime.now().withNano(0)).total(alimento.getPrecio()).build());
        };
    }
}
