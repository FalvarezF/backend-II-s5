package com.petsalud.backendpetsalud.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Credenciales para iniciar sesión")
public record LoginRequest(
        @Schema(description = "Email del usuario", example = "vet@petsalud.cl")
        String email,
        @Schema(description = "Contraseña del usuario", example = "Vet12345")
        String password
) {
}
