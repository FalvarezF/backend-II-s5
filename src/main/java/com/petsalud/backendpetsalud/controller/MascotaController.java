package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.service.MascotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/mascotas")
@Tag(name = "Mascotas", description = "Registro y administración de mascotas. Las representaciones con contenido enlazan con el propietario, las citas y los expedientes.")
@SecurityRequirement(name = "bearerAuth")
public class MascotaController {

    @Autowired
    private MascotaService mascotaService;

    @PostMapping("/propietario/{propietarioId}")
    @Operation(summary = "Registrar una mascota",
            description = "Registra una mascota para el propietario indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Mascota registrada"),
            @ApiResponse(responseCode = "409", description = "La mascota entra en conflicto con datos existentes",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PreAuthorize("@acceso.esPersonalOMismoUsuario(#propietarioId)")
    public ResponseEntity<EntityModel<Mascota>> registrarMascota(
            @PathVariable Long propietarioId, @RequestBody Mascota mascota) {
        Mascota nuevaMascota = mascotaService.registrarMascota(mascota, propietarioId);
        EntityModel<Mascota> modelo = toModel(nuevaMascota);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una mascota por ID",
            description = "Devuelve la mascota identificada por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota encontrada"),
            @ApiResponse(responseCode = "404", description = "Mascota no encontrada")
    })
    @PreAuthorize("@acceso.puedeAccederAMascota(#id)")
    public ResponseEntity<EntityModel<Mascota>> obtenerMascotaPorId(@PathVariable Long id) {
        return mascotaService.obtenerMascotaPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar una mascota",
            description = "Actualiza los datos de la mascota identificada.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascota actualizada"),
            @ApiResponse(responseCode = "409", description = "La actualización entra en conflicto con datos existentes",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PreAuthorize("@acceso.puedeAccederAMascota(#id)")
    public ResponseEntity<EntityModel<Mascota>> actualizarMascota(
            @PathVariable Long id, @RequestBody Mascota mascota) {
        Mascota mascotaActualizada = mascotaService.actualizarMascota(id, mascota);
        return ResponseEntity.ok(toModel(mascotaActualizada));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar una mascota",
            description = "Elimina la mascota identificada por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Mascota eliminada")
    })
    public ResponseEntity<Void> eliminarMascota(@PathVariable Long id) {
        mascotaService.eliminarMascota(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/propietario/{propietarioId}")
    @Operation(summary = "Listar mascotas de un propietario",
            description = "Devuelve las mascotas asociadas al propietario indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mascotas del propietario obtenidas")
    })
    @PreAuthorize("@acceso.esPersonalOMismoUsuario(#propietarioId)")
    public ResponseEntity<CollectionModel<EntityModel<Mascota>>> listarMascotasPorPropietario(
            @PathVariable Long propietarioId) {
        List<Mascota> mascotas = mascotaService.listarMascotasPorPropietario(propietarioId);
        Link self = linkTo(methodOn(MascotaController.class)
                .listarMascotasPorPropietario(propietarioId)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(mascotas, self));
    }

    private EntityModel<Mascota> toModel(Mascota mascota) {
        EntityModel<Mascota> model = EntityModel.of(mascota);
        model.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascota.getId())).withSelfRel());
        if (mascota.getPropietario() != null) {
            model.add(linkTo(methodOn(UsuarioController.class)
                    .obtenerUsuarioPorId(mascota.getPropietario().getId())).withRel("propietario"));
        }
        model.add(linkTo(methodOn(CitaController.class)
                .listarCitasPorMascota(mascota.getId())).withRel("citas"));
        model.add(linkTo(methodOn(ExpedienteMedicoController.class)
                .listarRegistrosPorMascota(mascota.getId())).withRel("expedientes"));
        return model;
    }

    private CollectionModel<EntityModel<Mascota>> toCollectionModel(List<Mascota> mascotas, Link self) {
        return CollectionModel.of(mascotas.stream().map(this::toModel).toList(), self);
    }
}
