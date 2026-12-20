package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.service.CitaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.Link;
import org.springframework.http.ProblemDetail;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas", description = "Agendamiento y seguimiento de citas veterinarias. Las representaciones con contenido enlazan con la mascota, sus expedientes y el veterinario.")
@SecurityRequirement(name = "bearerAuth")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @Operation(summary = "Agendar una cita", description = "Agenda una cita para una mascota con un veterinario.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cita creada"),
            @ApiResponse(responseCode = "400", description = "Parámetros inválidos o fecha con formato incorrecto",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Mascota o veterinario no encontrado",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Horario ocupado",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping
    @PreAuthorize("@acceso.puedeAccederAMascota(#mascotaId)")
    public ResponseEntity<EntityModel<Cita>> agendarCita(
            @RequestParam Long mascotaId,
            @RequestParam Long veterinarioId,
            @Parameter(description = "Fecha y hora local de la cita en formato ISO-8601.",
                    example = "2026-12-01T10:00:00")
            @RequestParam String fechaHora,
            @RequestParam String motivo) {
        LocalDateTime fechaHoraParsed = LocalDateTime.parse(fechaHora);
        Cita nuevaCita = citaService.agendarCita(mascotaId, veterinarioId, fechaHoraParsed, motivo);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(nuevaCita.getId())
                .toUri();
        return ResponseEntity.created(location).body(toModel(nuevaCita));
    }

    @Operation(
        summary = "Listar todas las citas",
        description = "Devuelve todas las citas registradas."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de citas obtenida")
    })
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarTodasLasCitas() {
        List<Cita> citas = citaService.listarTodasLasCitas();
        Link self = linkTo(methodOn(CitaController.class).listarTodasLasCitas()).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(citas, self));
    }

    @Operation(summary = "Obtener una cita por ID", description = "Retorna los detalles de una cita específica.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita encontrada"),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
   @GetMapping("/{id}")
    @PreAuthorize("@acceso.puedeAccederACita(#id)")
    public ResponseEntity<EntityModel<Cita>> obtenerCitaPorId(@PathVariable Long id) {
        Cita cita = citaService.obtenerCitaPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));

        return ResponseEntity.ok(toModel(cita));
    }

    @Operation(summary = "Actualizar el estado de una cita")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Estado inválido",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PutMapping("/{id}/estado")
    public ResponseEntity<EntityModel<Cita>> actualizarEstadoCita(
            @PathVariable Long id,
            @Parameter(description = "Nuevo estado admitido por las reglas del servicio.")
            @RequestParam String estado) {
        Cita citaActualizada = citaService.actualizarEstadoCita(id, estado);
        return ResponseEntity.ok(toModel(citaActualizada));
    }

    @Operation(summary = "Cancelar una cita", description = "Elimina la cita identificada.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cita cancelada"),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("@acceso.puedeAccederACita(#id)")
    public ResponseEntity<Void> cancelarCita(@PathVariable Long id) {
        citaService.cancelarCita(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
        summary = "Listar citas de una mascota",
        description = "Devuelve las citas asociadas al identificador de mascota indicado."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Citas de la mascota obtenidas")
    })
    @GetMapping("/mascota/{mascotaId}")
    @PreAuthorize("@acceso.puedeAccederAMascota(#mascotaId)")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorMascota(@PathVariable Long mascotaId) {
        List<Cita> citas = citaService.listarCitasPorMascota(mascotaId);
        Link self = linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(citas, self));
    }

    @Operation(
        summary = "Listar citas de un veterinario",
        description = "Devuelve las citas asociadas al identificador de veterinario indicado."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Citas del veterinario obtenidas")
    })
    @GetMapping("/veterinario/{veterinarioId}")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasPorVeterinario(
            @PathVariable Long veterinarioId) {
        List<Cita> citas = citaService.listarCitasPorVeterinario(veterinarioId);
        Link self = linkTo(methodOn(CitaController.class).listarCitasPorVeterinario(veterinarioId)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(citas, self));
    }

    @Operation(
        summary = "Listar citas entre fechas",
        description = "Devuelve las citas que se encuentran entre las fechas de inicio y fin indicadas."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Citas del rango obtenidas"),
            @ApiResponse(responseCode = "400", description = "Fechas inválidas o parámetros faltantes",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/entre-fechas")
    public ResponseEntity<CollectionModel<EntityModel<Cita>>> listarCitasEntreFechas(
            @Parameter(description = "Inicio del rango en formato ISO-8601 local.",
                    example = "2026-12-01T00:00:00")
            @RequestParam String inicio,
            @Parameter(description = "Fin del rango en formato ISO-8601 local.",
                    example = "2026-12-31T23:59:59")
            @RequestParam String fin) {
        LocalDateTime inicioParsed = LocalDateTime.parse(inicio);
        LocalDateTime finParsed = LocalDateTime.parse(fin);
        List<Cita> citas = citaService.listarCitasEntreFechas(inicioParsed, finParsed);
        Link self = linkTo(methodOn(CitaController.class).listarCitasEntreFechas(inicio, fin)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(citas, self));
    }

    private EntityModel<Cita> toModel(Cita cita) {
        EntityModel<Cita> model = EntityModel.of(cita);
        model.add(linkTo(methodOn(CitaController.class).obtenerCitaPorId(cita.getId())).withSelfRel());

        if (cita.getMascota() != null) {
            Long mascotaId = cita.getMascota().getId();
            model.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            model.add(linkTo(methodOn(ExpedienteMedicoController.class)
                    .listarRegistrosPorMascota(mascotaId)).withRel("expedientes"));
        }
        if (cita.getVeterinario() != null) {
            model.add(linkTo(methodOn(UsuarioController.class)
                    .obtenerUsuarioPorId(cita.getVeterinario().getId())).withRel("veterinario"));
        }
        return model;
    }

    private CollectionModel<EntityModel<Cita>> toCollectionModel(List<Cita> citas, Link self) {
        return CollectionModel.of(citas.stream().map(this::toModel).toList(), self);
    }
}
