package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/expedientes")
@Tag(name = "Expedientes médicos", description = "Registro y consulta de diagnósticos, tratamientos y observaciones. Las representaciones con contenido enlazan con la mascota, sus citas y el veterinario.")
@SecurityRequirement(name = "bearerAuth")
public class ExpedienteMedicoController {

    @Autowired
    private ExpedienteMedicoService expedienteMedicoService;

    @Operation(summary = "Crear un expediente médico",
            description = "Registra un expediente asociado a una mascota y al veterinario responsable.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Expediente creado"),
            @ApiResponse(responseCode = "400", description = "Datos o parámetros inválidos")
    })
    @PostMapping
    public ResponseEntity<EntityModel<ExpedienteMedico>> agregarRegistro(
            @RequestParam Long mascotaId,
            @RequestParam Long veterinarioId,
            @RequestBody ExpedienteMedico registro) {
        ExpedienteMedico nuevoRegistro = expedienteMedicoService.agregarRegistro(mascotaId, veterinarioId, registro);
        EntityModel<ExpedienteMedico> modelo = toModel(nuevoRegistro);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @Operation(
        summary = "Listar todos los expedientes médicos",
        description = "Devuelve todos los expedientes registrados."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de expedientes obtenida")
    })
    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarTodosLosRegistros() {
        List<ExpedienteMedico> registros = expedienteMedicoService.listarTodosLosRegistros();
        Link self = linkTo(methodOn(ExpedienteMedicoController.class).listarTodosLosRegistros()).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(registros, self));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un expediente por ID",
            description = "Devuelve el expediente médico identificado por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expediente encontrado"),
            @ApiResponse(responseCode = "404", description = "Expediente no encontrado")
    })
    public ResponseEntity<EntityModel<ExpedienteMedico>> obtenerRegistroPorId(@PathVariable Long id) {
        return expedienteMedicoService.obtenerRegistroPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/mascota/{mascotaId}")
    @Operation(summary = "Listar expedientes de una mascota",
            description = "Devuelve los expedientes asociados a la mascota indicada.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expedientes obtenidos")
    })
    public ResponseEntity<CollectionModel<EntityModel<ExpedienteMedico>>> listarRegistrosPorMascota(
            @PathVariable Long mascotaId) {
        List<ExpedienteMedico> registros = expedienteMedicoService.listarRegistrosPorMascota(mascotaId);
        Link self = linkTo(methodOn(ExpedienteMedicoController.class)
                .listarRegistrosPorMascota(mascotaId)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(registros, self));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un expediente médico",
            description = "Elimina el expediente identificado por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Expediente eliminado")
    })
    public ResponseEntity<Void> eliminarRegistro(@PathVariable Long id) {
        expedienteMedicoService.eliminarRegistro(id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<ExpedienteMedico> toModel(ExpedienteMedico registro) {
        EntityModel<ExpedienteMedico> model = EntityModel.of(registro);
        model.add(linkTo(methodOn(ExpedienteMedicoController.class)
                .obtenerRegistroPorId(registro.getId())).withSelfRel());
        if (registro.getMascota() != null) {
            Long mascotaId = registro.getMascota().getId();
            model.add(linkTo(methodOn(MascotaController.class).obtenerMascotaPorId(mascotaId)).withRel("mascota"));
            model.add(linkTo(methodOn(CitaController.class).listarCitasPorMascota(mascotaId)).withRel("citas"));
        }
        if (registro.getVeterinario() != null) {
            model.add(linkTo(methodOn(UsuarioController.class)
                    .obtenerUsuarioPorId(registro.getVeterinario().getId())).withRel("veterinario"));
        }
        return model;
    }

    private CollectionModel<EntityModel<ExpedienteMedico>> toCollectionModel(
            List<ExpedienteMedico> registros, Link self) {
        return CollectionModel.of(registros.stream().map(this::toModel).toList(), self);
    }
}
