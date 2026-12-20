package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.NotificacionRepository;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import com.petsalud.backendpetsalud.security.JwtService;
import com.petsalud.backendpetsalud.security.UsuarioDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Matriz de autorización por rol del caso PETSALUD (ADMIN, VETERINARIO, CLIENTE) y
 * validación de pertenencia: un cliente solo accede a sus propios datos.
 * Usa la aplicación completa con H2 y tokens JWT reales; cada prueba se revierte al terminar.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AutorizacionPorRolTest {

    @Autowired private MockMvc mvc;
    @Autowired private JwtService jwtService;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private MascotaRepository mascotas;
    @Autowired private CitaRepository citas;
    @Autowired private ProductoRepository productos;
    @Autowired private VentaRepository ventas;
    @Autowired private NotificacionRepository notificaciones;

    private String tokenAdmin;
    private String tokenVet;
    private String tokenCliente;
    private Usuario vet;
    private Usuario cliente;
    private Usuario otroCliente;
    private Mascota mascotaCliente;
    private Mascota mascotaOtro;
    private Cita citaCliente;
    private Producto producto;
    private Venta ventaOtro;
    private Notificacion notificacionOtro;

    @BeforeEach
    void prepararDatos() {
        Usuario admin = crearUsuario("admin.test@petsalud.cl", Rol.ADMIN);
        vet = crearUsuario("vet.test@petsalud.cl", Rol.VETERINARIO);
        cliente = crearUsuario("cliente.test@petsalud.cl", Rol.CLIENTE);
        otroCliente = crearUsuario("otro.test@petsalud.cl", Rol.CLIENTE);

        mascotaCliente = mascotas.save(Mascota.builder().nombre("Luna").especie("Canina").propietario(cliente).build());
        mascotaOtro = mascotas.save(Mascota.builder().nombre("Michi").especie("Felina").propietario(otroCliente).build());

        citaCliente = citas.save(Cita.builder().mascota(mascotaCliente).veterinario(vet).estado("Agendada")
                .motivo("Control").fechaHora(LocalDateTime.now().plusDays(3).truncatedTo(ChronoUnit.MINUTES)).build());

        producto = productos.save(Producto.builder().nombre("Alimento test").precio(new BigDecimal("1000"))
                .stock(10).categoria("Alimentos").build());
        ventaOtro = ventas.save(Venta.builder().usuario(otroCliente).productos(List.of(producto))
                .total(producto.getPrecio()).fecha(LocalDateTime.now()).build());
        notificacionOtro = notificaciones.save(Notificacion.builder().usuario(otroCliente).mensaje("Promoción")
                .tipo("Promoción").leida(false).fecha(LocalDateTime.now()).build());

        tokenAdmin = token(admin);
        tokenVet = token(vet);
        tokenCliente = token(cliente);
    }

    // ---------- Autenticación ----------

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(get("/api/productos")).andExpect(status().isUnauthorized());
    }

    @Test
    void accesoDenegadoRespondeProblemDetail() throws Exception {
        como(tokenCliente, get("/api/usuarios"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").value("Acceso denegado"));
    }

    // ---------- Usuarios: datos personales ----------

    @Test
    void soloElAdminListaTodosLosUsuarios() throws Exception {
        como(tokenAdmin, get("/api/usuarios")).andExpect(status().isOk());
        como(tokenVet, get("/api/usuarios")).andExpect(status().isForbidden());
        como(tokenCliente, get("/api/usuarios")).andExpect(status().isForbidden());
    }

    @Test
    void elClienteSoloVeSuPropioPerfil() throws Exception {
        como(tokenCliente, get("/api/usuarios/" + cliente.getId())).andExpect(status().isOk());
        como(tokenCliente, get("/api/usuarios/" + otroCliente.getId())).andExpect(status().isForbidden());
    }

    // ---------- Expedientes clínicos ----------

    @Test
    void soloElPersonalClinicoConsultaExpedientes() throws Exception {
        como(tokenVet, get("/api/expedientes")).andExpect(status().isOk());
        como(tokenAdmin, get("/api/expedientes")).andExpect(status().isOk());
        como(tokenCliente, get("/api/expedientes")).andExpect(status().isForbidden());
        como(tokenCliente, get("/api/expedientes/mascota/" + mascotaCliente.getId())).andExpect(status().isForbidden());
    }

    @Test
    void soloElPersonalClinicoActualizaExpedientes() throws Exception {
        String registro = "{\"descripcion\":\"Control\",\"diagnostico\":\"Sana\",\"tratamiento\":\"Ninguno\"}";
        String url = "/api/expedientes?mascotaId=" + mascotaCliente.getId() + "&veterinarioId=" + vet.getId();
        como(tokenVet, post(url).contentType(MediaType.APPLICATION_JSON).content(registro))
                .andExpect(status().is2xxSuccessful());
        como(tokenCliente, post(url).contentType(MediaType.APPLICATION_JSON).content(registro))
                .andExpect(status().isForbidden());
    }

    // ---------- Citas ----------

    @Test
    void elClienteAgendaCitasSoloParaSusMascotas() throws Exception {
        String fecha = LocalDateTime.now().plusDays(10).truncatedTo(ChronoUnit.MINUTES).toString();
        como(tokenCliente, post("/api/citas")
                .param("mascotaId", mascotaCliente.getId().toString())
                .param("veterinarioId", vet.getId().toString())
                .param("fechaHora", fecha).param("motivo", "Vacuna"))
                .andExpect(status().isCreated());
        como(tokenCliente, post("/api/citas")
                .param("mascotaId", mascotaOtro.getId().toString())
                .param("veterinarioId", vet.getId().toString())
                .param("fechaHora", fecha).param("motivo", "Vacuna"))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloElPersonalClinicoCambiaElEstadoDeUnaCita() throws Exception {
        String url = "/api/citas/" + citaCliente.getId() + "/estado";
        como(tokenCliente, put(url).param("estado", "Completada")).andExpect(status().isForbidden());
        como(tokenVet, put(url).param("estado", "Completada")).andExpect(status().isOk());
    }

    @Test
    void laAgendaCompletaEsSoloDelPersonal() throws Exception {
        como(tokenVet, get("/api/citas")).andExpect(status().isOk());
        como(tokenCliente, get("/api/citas")).andExpect(status().isForbidden());
        como(tokenCliente, get("/api/citas/" + citaCliente.getId())).andExpect(status().isOk());
    }

    // ---------- Inventario ----------

    @Test
    void soloElAdminAdministraElInventario() throws Exception {
        String nuevo = "{\"nombre\":\"Collar test\",\"precio\":5000,\"stock\":5,\"categoria\":\"Accesorios\"}";
        como(tokenAdmin, post("/api/productos").contentType(MediaType.APPLICATION_JSON).content(nuevo))
                .andExpect(status().is2xxSuccessful());
        como(tokenVet, post("/api/productos").contentType(MediaType.APPLICATION_JSON).content(nuevo))
                .andExpect(status().isForbidden());
        como(tokenCliente, post("/api/productos").contentType(MediaType.APPLICATION_JSON).content(nuevo))
                .andExpect(status().isForbidden());
        como(tokenCliente, delete("/api/productos/" + producto.getId())).andExpect(status().isForbidden());
    }

    @Test
    void elStockBajoEsSoloDelAdminYElCatalogoEsDeTodos() throws Exception {
        como(tokenAdmin, get("/api/productos/stock-bajo").param("cantidad", "5")).andExpect(status().isOk());
        como(tokenVet, get("/api/productos/stock-bajo").param("cantidad", "5")).andExpect(status().isForbidden());
        como(tokenCliente, get("/api/productos")).andExpect(status().isOk());
    }

    // ---------- Ventas ----------

    @Test
    void elClienteCompraSoloASuNombreYElVeterinarioNoVende() throws Exception {
        String carrito = "[" + producto.getId() + "]";
        como(tokenCliente, post("/api/ventas").param("usuarioId", cliente.getId().toString())
                .contentType(MediaType.APPLICATION_JSON).content(carrito))
                .andExpect(status().is2xxSuccessful());
        como(tokenCliente, post("/api/ventas").param("usuarioId", otroCliente.getId().toString())
                .contentType(MediaType.APPLICATION_JSON).content(carrito))
                .andExpect(status().isForbidden());
        como(tokenVet, post("/api/ventas").param("usuarioId", cliente.getId().toString())
                .contentType(MediaType.APPLICATION_JSON).content(carrito))
                .andExpect(status().isForbidden());
    }

    @Test
    void elClienteNoVeComprasAjenas() throws Exception {
        como(tokenCliente, get("/api/ventas/" + ventaOtro.getId())).andExpect(status().isForbidden());
        como(tokenCliente, get("/api/ventas/usuario/" + otroCliente.getId())).andExpect(status().isForbidden());
        como(tokenAdmin, get("/api/ventas/" + ventaOtro.getId())).andExpect(status().isOk());
    }

    // ---------- Mascotas, notificaciones y recompensas ----------

    @Test
    void elClienteSoloVeSusMascotas() throws Exception {
        como(tokenCliente, get("/api/mascotas/propietario/" + cliente.getId())).andExpect(status().isOk());
        como(tokenCliente, get("/api/mascotas/propietario/" + otroCliente.getId())).andExpect(status().isForbidden());
        como(tokenCliente, get("/api/mascotas/" + mascotaOtro.getId())).andExpect(status().isForbidden());
        como(tokenVet, get("/api/mascotas/" + mascotaOtro.getId())).andExpect(status().isOk());
    }

    @Test
    void elClienteSoloVeSusNotificacionesYNoLasEnvia() throws Exception {
        como(tokenCliente, get("/api/notificaciones/usuario/" + otroCliente.getId())).andExpect(status().isForbidden());
        como(tokenCliente, get("/api/notificaciones/" + notificacionOtro.getId())).andExpect(status().isForbidden());
        como(tokenCliente, post("/api/notificaciones/usuario/" + cliente.getId())
                .contentType(MediaType.APPLICATION_JSON).content("{\"mensaje\":\"x\",\"tipo\":\"Promoción\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloElAdminAsignaPuntos() throws Exception {
        String puntos = "{\"puntos\":100,\"descripcion\":\"Compra\"}";
        como(tokenCliente, post("/api/recompensas/usuario/" + cliente.getId())
                .contentType(MediaType.APPLICATION_JSON).content(puntos))
                .andExpect(status().isForbidden());
        como(tokenAdmin, post("/api/recompensas/usuario/" + cliente.getId())
                .contentType(MediaType.APPLICATION_JSON).content(puntos))
                .andExpect(status().is2xxSuccessful());
    }

    // ---------- Utilidades ----------

    private Usuario crearUsuario(String email, Rol rol) {
        return usuarios.save(Usuario.builder().email(email).password(UUID.randomUUID().toString())
                .nombre("Test").apellido(rol.name()).rol(rol).build());
    }

    private String token(Usuario usuario) {
        return jwtService.generarToken(new UsuarioDetails(usuario));
    }

    private ResultActions como(String token, MockHttpServletRequestBuilder peticion) throws Exception {
        return mvc.perform(peticion.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }
}
