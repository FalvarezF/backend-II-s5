package com.petsalud.backendpetsalud.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Seguridad sin estado con JWT.
 * - Rutas públicas: Swagger/OpenAPI, /error, POST /api/auth/login y POST /api/usuarios/registro.
 * - El resto exige el encabezado "Authorization: Bearer <token>" (ver JwtAuthenticationFilter).
 * - Autorización por rol (ADMIN, VETERINARIO, CLIENTE) en las reglas de rutas de abajo; la
 *   pertenencia de los datos ("un cliente solo ve lo suyo") se valida con @PreAuthorize y ControlAcceso.
 * - CSRF desactivado: el token viaja en un encabezado, no en una cookie, así que no aplica.
 * - HTTP Basic y formulario de login desactivados.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String VETERINARIO = "VETERINARIO";
    private static final String CLIENTE = "CLIENTE";

    @Autowired
    private UsuarioDetailsService usuarioDetailsService;

    @Bean
    public JwtService jwtService(@Value("${jwt.secret}") String secreto,
                                 @Value("${jwt.expiration}") long expiracionMs) {
        return new JwtService(secreto, expiracionMs);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/error"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/usuarios/registro").permitAll()

                        // Usuarios: los datos personales de todos solo los ve el administrador.
                        .requestMatchers(HttpMethod.GET, "/api/usuarios").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/usuarios/**").hasAuthority(ADMIN)

                        // Expedientes clínicos (datos sensibles): solo personal clínico; eliminar, solo admin.
                        .requestMatchers(HttpMethod.DELETE, "/api/expedientes/**").hasAuthority(ADMIN)
                        .requestMatchers("/api/expedientes/**").hasAnyAuthority(VETERINARIO, ADMIN)

                        // Mascotas: eliminar, solo admin (el resto se valida por pertenencia).
                        .requestMatchers(HttpMethod.DELETE, "/api/mascotas/**").hasAuthority(ADMIN)

                        // Citas: la agenda completa y el cambio de estado son del personal clínico.
                        .requestMatchers(HttpMethod.GET, "/api/citas", "/api/citas/entre-fechas",
                                "/api/citas/veterinario/**").hasAnyAuthority(VETERINARIO, ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/citas/*/estado").hasAnyAuthority(VETERINARIO, ADMIN)

                        // Inventario: el catálogo es visible para todos; administrarlo, solo admin.
                        .requestMatchers(HttpMethod.GET, "/api/productos/stock-bajo").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/productos/**").authenticated()
                        .requestMatchers("/api/productos/**").hasAuthority(ADMIN)

                        // Ventas: compra el cliente (o el admin en caja); el listado completo, solo admin.
                        .requestMatchers(HttpMethod.POST, "/api/ventas").hasAnyAuthority(CLIENTE, ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/ventas").hasAuthority(ADMIN)

                        // Fidelización: asignar o quitar puntos, solo admin.
                        .requestMatchers(HttpMethod.POST, "/api/recompensas/**").hasAuthority(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/recompensas/**").hasAuthority(ADMIN)

                        // Notificaciones (promociones, recordatorios de salud): las envía el personal.
                        .requestMatchers(HttpMethod.POST, "/api/notificaciones/**").hasAnyAuthority(VETERINARIO, ADMIN)

                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) -> problema(response,
                                HttpStatus.UNAUTHORIZED, "No autenticado",
                                "Debe enviar un token JWT válido en el encabezado Authorization: Bearer <token>."))
                        .accessDeniedHandler((request, response, e) -> problema(response,
                                HttpStatus.FORBIDDEN, "Acceso denegado",
                                "Su rol no tiene permiso para este recurso."))
                )
                .userDetailsService(usuarioDetailsService)
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, usuarioDetailsService),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Lo usa AuthController para validar email y contraseña antes de emitir el token.
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    // Respuestas 401/403 en formato RFC 7807, igual que el resto de errores de la API.
    private static void problema(HttpServletResponse response, HttpStatus status,
                                 String titulo, String detalle) throws IOException {
        response.setStatus(status.value());
        if (status == HttpStatus.UNAUTHORIZED) {
            response.setHeader("WWW-Authenticate", "Bearer");
        }
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + titulo
                + "\",\"status\":" + status.value() + ",\"detail\":\"" + detalle + "\"}");
    }
}
