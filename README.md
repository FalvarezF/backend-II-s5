# PETSALUD Backend

API REST para la gestión de mascotas, citas médicas, expedientes, productos, ventas, recompensas, notificaciones y usuarios.

## Arquitectura y estructura

El repositorio contiene una aplicación Spring Boot organizada por responsabilidades. Los módulos de negocio se ejecutan dentro de la misma aplicación; no son servicios independientes desplegables.

```text
src/main/java/com/petsalud/backendpetsalud/
├── config/       Configuración OpenAPI
├── controller/   Endpoints REST, documentación OpenAPI y representaciones HATEOAS
├── entity/       Entidades persistidas con JPA
├── exception/    Excepciones de dominio
├── repository/   Acceso a datos con Spring Data JPA
├── security/     Autenticación y autorización con Spring Security
└── service/      Reglas de negocio

src/test/java/    Pruebas unitarias y de integración
```

Los controladores delegan las operaciones a los servicios, y estos utilizan los repositorios para acceder a las entidades. Los principales prefijos de recursos son `/api/mascotas`, `/api/citas`, `/api/expedientes`, `/api/productos`, `/api/ventas`, `/api/recompensas`, `/api/notificaciones` y `/api/usuarios`. El contrato completo de rutas, parámetros y respuestas se genera desde las anotaciones OpenAPI de los controladores.

## Tecnologías

- Java 17
- Spring Boot 3
- Spring Web y Spring Data JPA
- Spring Security
- Spring HATEOAS
- springdoc-openapi
- H2
- JUnit 5, Mockito y JaCoCo

## Requisitos

- Java 17 o superior

El proyecto incluye el wrapper de Maven, por lo que no es necesario instalar Maven por separado.

## Ejecutar la aplicación

En Windows (`SEED_PASSWORD` es la clave de los usuarios de prueba `admin@petsalud.cl`, `vet@petsalud.cl` y `cliente@petsalud.cl`):

```powershell
$env:SEED_PASSWORD="<clave>"; .\mvnw.cmd spring-boot:run
```

Al iniciar localmente en el puerto predeterminado, la documentación queda disponible en:

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Spring Security permite el acceso a Swagger UI y `/v3/api-docs/**`, así como a `POST /api/usuarios/registro` y `POST /api/auth/login`. Las demás rutas de recursos implementadas requieren un token JWT en el encabezado `Authorization: Bearer <token>`. La consulta de expedientes también exige autoridad `VETERINARIO` o `ADMIN`.

## OpenAPI y HATEOAS

La configuración general de OpenAPI está en `config/OpenApiConfig.java`. Los controladores usan `@Tag` para agrupar recursos, `@Operation` para describir operaciones y `@ApiResponses` para declarar respuestas.

Las respuestas que representan un recurso usan `EntityModel`; las respuestas de listado usan `CollectionModel` con un enlace propio y enlaces navegables por elemento. Los enlaces relacionados conectan, por ejemplo, citas con mascotas, expedientes y veterinarios; y usuarios con sus mascotas, ventas, recompensas y notificaciones. Los `DELETE` y las operaciones que devuelven `204 No Content` mantienen una respuesta sin cuerpo.

## Ejecutar las pruebas

```powershell
.\mvnw.cmd clean verify
```

El comando ejecuta las pruebas y genera reportes:

- JaCoCo HTML: `target/site/jacoco/index.html`
- JaCoCo XML: `target/site/jacoco/jacoco.xml`
- Resultados de pruebas: `target/surefire-reports/`

## Base de datos

La configuración actual usa H2 en memoria. Los datos no se conservan al reiniciar la aplicación. El microchip de una mascota es opcional, pero no puede repetirse; los duplicados producen `409 Conflict`.
