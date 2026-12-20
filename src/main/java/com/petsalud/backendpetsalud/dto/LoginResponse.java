package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Token JWT emitido al iniciar sesión")
public record LoginResponse(
        @Schema(description = "Token JWT que se envía en Authorization: Bearer <token>")
        String token,
        @Schema(description = "Tipo de token", example = "Bearer")
        String tipo,
        @Schema(description = "Segundos hasta que el token expira", example = "3600")
        long expiraEnSegundos,
        @Schema(description = "Email del usuario autenticado", example = "vet@petsalud.cl")
        String email,
        @Schema(description = "Rol del usuario", example = "VETERINARIO")
        String rol
) {
}
