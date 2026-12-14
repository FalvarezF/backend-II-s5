package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import com.petsalud.backendpetsalud.service.CitaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.EntityModel;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "Citas", description = "Agendamiento y seguimiento de citas veterinarias")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @Operation(summary = "Agendar una cita", description = "Agenda una cita para una mascota con un veterinario.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cita creada"),
            @ApiResponse(responseCode = "400", description = "Parámetros inválidos o fecha con formato incorrecto"),
            @ApiResponse(responseCode = "404", description = "Mascota o veterinario no encontrado"),
            @ApiResponse(responseCode = "409", description = "Horario ocupado")
    })
    @PostMapping
    public ResponseEntity<Cita> agendarCita(
            @RequestParam Long mascotaId,
            @RequestParam Long veterinarioId,
            @RequestParam String fechaHora, // Formato ISO 8601
            @RequestParam String motivo) {
        LocalDateTime fechaHoraParsed = LocalDateTime.parse(fechaHora);
        Cita nuevaCita = citaService.agendarCita(mascotaId, veterinarioId, fechaHoraParsed, motivo);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(nuevaCita.getId())
                .toUri();
        return ResponseEntity.created(location).body(nuevaCita);
    }

    @Operation(
        summary = "Listar todas las citas",
        description = "Devuelve todas las citas registradas."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de citas obtenida")
    })
    @GetMapping
    public ResponseEntity<List<Cita>> listarTodasLasCitas() {
        List<Cita> citas = citaService.listarTodasLasCitas();
        return ResponseEntity.ok(citas);
    }

    @Operation(summary = "Obtener una cita por ID", description = "Retorna los detalles de una cita específica.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cita encontrada"),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada")
    })
   @GetMapping("/{id}")
    public ResponseEntity<EntityModel<Cita>> obtenerCitaPorId(@PathVariable Long id) {
        Cita cita = citaService.obtenerCitaPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Cita no encontrada"));

        EntityModel<Cita> modelo = EntityModel.of(cita);
        modelo.add(linkTo(methodOn(CitaController.class).obtenerCitaPorId(id)).withSelfRel());
        modelo.add(linkTo(methodOn(MascotaController.class)
                .obtenerMascotaPorId(cita.getMascota().getId())).withRel("mascota"));
        modelo.add(linkTo(methodOn(ExpedienteMedicoController.class).listarRegistrosPorMascota(cita.getMascota().getId())).withRel("expedientes"));
        modelo.add(linkTo(methodOn(UsuarioController.class)
                .obtenerUsuarioPorId(cita.getVeterinario().getId())).withRel("veterinario"));

        return ResponseEntity.ok(modelo);
    }

    @Operation(summary = "Actualizar el estado de una cita")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Estado inválido"),
            @ApiResponse(responseCode = "404", description = "Cita no encontrada")
    })
    @PutMapping("/{id}/estado")
    public ResponseEntity<Cita> actualizarEstadoCita(@PathVariable Long id, @RequestParam String estado) {
        Cita citaActualizada = citaService.actualizarEstadoCita(id, estado);
        return ResponseEntity.ok(citaActualizada);
    }

    @Operation(summary = "Cancelar una cita", description = "Elimina la cita identificada.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cita cancelada")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelarCita(@PathVariable Long id) {
        citaService.cancelarCita(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
        summary = "Listar citas de una mascota",
        description = "Devuelve las citas asociadas al identificador de mascota indicado."
    )
    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<List<Cita>> listarCitasPorMascota(@PathVariable Long mascotaId) {
        List<Cita> citas = citaService.listarCitasPorMascota(mascotaId);
        return ResponseEntity.ok(citas);
    }

    @Operation(
        summary = "Listar citas de un veterinario",
        description = "Devuelve las citas asociadas al identificador de veterinario indicado."
    )
    @GetMapping("/veterinario/{veterinarioId}")
    public ResponseEntity<List<Cita>> listarCitasPorVeterinario(@PathVariable Long veterinarioId) {
        List<Cita> citas = citaService.listarCitasPorVeterinario(veterinarioId);
        return ResponseEntity.ok(citas);
    }

    @Operation(
        summary = "Listar citas entre fechas",
        description = "Devuelve las citas que se encuentran entre las fechas de inicio y fin indicadas."
    )
    @GetMapping("/entre-fechas")
    public ResponseEntity<List<Cita>> listarCitasEntreFechas(
            @RequestParam String inicio,
            @RequestParam String fin) {
        LocalDateTime inicioParsed = LocalDateTime.parse(inicio);
        LocalDateTime finParsed = LocalDateTime.parse(fin);
        List<Cita> citas = citaService.listarCitasEntreFechas(inicioParsed, finParsed);
        return ResponseEntity.ok(citas);
    }

    
}
