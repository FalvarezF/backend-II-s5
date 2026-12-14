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
        name = "basicAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "basic",
        description = "Autenticación HTTP Basic. Las credenciales se envían en cada solicitud protegida."
)
public class OpenApiConfig {
}
