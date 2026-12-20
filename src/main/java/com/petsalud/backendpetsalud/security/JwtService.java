package com.petsalud.backendpetsalud.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Genera y valida los tokens JWT de la API.
 * El token lleva el email como "subject", el rol como dato informativo y una fecha de expiración.
 * Se firma con HMAC-SHA usando la clave de la propiedad jwt.secret (variable de entorno JWT_SECRET).
 * Se crea como bean en SecurityConfig.
 */
public class JwtService {

    private final SecretKey clave;
    private final long expiracionMs;

    public JwtService(String secretoBase64, long expiracionMs) {
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoBase64));
        this.expiracionMs = expiracionMs;
    }

    public String generarToken(UserDetails usuario) {
        Date ahora = new Date();
        String rol = usuario.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse(null);
        return Jwts.builder()
                .subject(usuario.getUsername())
                .claim("rol", rol)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expiracionMs))
                .signWith(clave)
                .compact();
    }

    /**
     * Devuelve el email del token si la firma y la expiración son válidas.
     *
     * @throws JwtException si el token está mal formado, fue alterado o expiró
     */
    public String extraerEmail(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public long getExpiracionMs() {
        return expiracionMs;
    }
}
