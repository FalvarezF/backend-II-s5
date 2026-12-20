package com.petsalud.backendpetsalud.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "API PETSALUD",
                version = "1.0.0",
                description = "API REST para la gestión veterinaria de mascotas, citas, expedientes, productos, ventas, notificaciones y recompensas."
        )
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Token JWT. Obténgalo en POST /api/auth/login y péguelo en Authorize (sin la palabra Bearer). "
                + "Se envía en cada solicitud protegida como Authorization: Bearer <token>."
)
public class OpenApiConfig {
}
