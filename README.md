# PetSalud Backend

API REST para gestionar mascotas, citas, expedientes médicos, usuarios y ventas de PetSalud.

## Tecnologías

- Java 17
- Spring Boot 3
- Spring Data JPA
- Spring Security
- H2
- JUnit 5, Mockito y JaCoCo

## Requisitos

- Java 17 o superior

El proyecto incluye el wrapper de Maven, así que no necesitas instalar Maven por separado.

## Ejecutar la aplicación

En Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

## Ejecutar las pruebas

```powershell
.\mvnw.cmd clean verify
```

El comando ejecuta las pruebas y genera reportes:

- JaCoCo HTML: `target/site/jacoco/index.html`
- JaCoCo XML: `target/site/jacoco/jacoco.xml`
- Resultados de pruebas: `target/surefire-reports/`

## Base de datos

La configuración actual usa H2 en memoria. Los datos no se conservan al reiniciar la aplicación.

El microchip de una mascota es opcional, pero no puede repetirse. Si se intenta registrar uno ya existente, la API responde con `409 Conflict`.

## Estructura

- `src/main/java`: aplicación, entidades, controladores, servicios y repositorios.
- `src/test/java`: pruebas unitarias y de integración.
