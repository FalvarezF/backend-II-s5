package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Recompensa;
import com.petsalud.backendpetsalud.service.RecompensaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/recompensas")
@Tag(name = "Recompensas", description = "Gestión de puntos y recompensas. Las representaciones con contenido enlazan con el usuario asociado.")
@SecurityRequirement(name = "bearerAuth")
public class RecompensaController {

    @Autowired
    private RecompensaService recompensaService;

    @PostMapping("/usuario/{usuarioId}")
    @Operation(summary = "Agregar una recompensa",
            description = "Registra una recompensa para el usuario indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Recompensa registrada")
    })
    public ResponseEntity<EntityModel<Recompensa>> agregarRecompensa(
            @PathVariable Long usuarioId, @RequestBody Recompensa recompensa) {
        Recompensa nuevaRecompensa = recompensaService.agregarRecompensa(usuarioId, recompensa);
        EntityModel<Recompensa> modelo = toModel(nuevaRecompensa);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una recompensa por ID",
            description = "Devuelve la recompensa identificada por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensa encontrada"),
            @ApiResponse(responseCode = "404", description = "Recompensa no encontrada")
    })
    @PreAuthorize("@acceso.puedeAccederARecompensa(#id)")
    public ResponseEntity<EntityModel<Recompensa>> obtenerRecompensaPorId(@PathVariable Long id) {
        return recompensaService.obtenerRecompensaPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar recompensas de un usuario",
            description = "Devuelve las recompensas asociadas al usuario indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recompensas obtenidas")
    })
    @PreAuthorize("@acceso.esAdminOMismoUsuario(#usuarioId)")
    public ResponseEntity<CollectionModel<EntityModel<Recompensa>>> listarRecompensasPorUsuario(
            @PathVariable Long usuarioId) {
        List<Recompensa> recompensas = recompensaService.listarRecompensasPorUsuario(usuarioId);
        Link self = linkTo(methodOn(RecompensaController.class)
                .listarRecompensasPorUsuario(usuarioId)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(recompensas, self));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar una recompensa",
            description = "Elimina la recompensa identificada por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Recompensa eliminada")
    })
    public ResponseEntity<Void> eliminarRecompensa(@PathVariable Long id) {
        recompensaService.eliminarRecompensa(id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<Recompensa> toModel(Recompensa recompensa) {
        EntityModel<Recompensa> model = EntityModel.of(recompensa);
        model.add(linkTo(methodOn(RecompensaController.class)
                .obtenerRecompensaPorId(recompensa.getId())).withSelfRel());
        if (recompensa.getUsuario() != null) {
            model.add(linkTo(methodOn(UsuarioController.class)
                    .obtenerUsuarioPorId(recompensa.getUsuario().getId())).withRel("usuario"));
        }
        return model;
    }

    private CollectionModel<EntityModel<Recompensa>> toCollectionModel(List<Recompensa> recompensas, Link self) {
        return CollectionModel.of(recompensas.stream().map(this::toModel).toList(), self);
    }
}
