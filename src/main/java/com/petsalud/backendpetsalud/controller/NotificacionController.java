package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Notificacion;
import com.petsalud.backendpetsalud.service.NotificacionService;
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
@RequestMapping("/api/notificaciones")
@Tag(name = "Notificaciones", description = "Envío y consulta de notificaciones. Las representaciones con contenido enlazan con el usuario y sus colecciones.")
@SecurityRequirement(name = "bearerAuth")
public class NotificacionController {

    @Autowired
    private NotificacionService notificacionService;

    @PostMapping("/usuario/{usuarioId}")
    @Operation(summary = "Enviar una notificación",
            description = "Crea una notificación para el usuario indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Notificación creada")
    })
    public ResponseEntity<EntityModel<Notificacion>> enviarNotificacion(
            @PathVariable Long usuarioId, @RequestBody Notificacion notificacion) {
        Notificacion nuevaNotificacion = notificacionService.enviarNotificacion(usuarioId, notificacion);
        EntityModel<Notificacion> modelo = toModel(nuevaNotificacion);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una notificación por ID",
            description = "Devuelve la notificación identificada por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificación encontrada"),
            @ApiResponse(responseCode = "404", description = "Notificación no encontrada")
    })
    @PreAuthorize("@acceso.puedeAccederANotificacion(#id)")
    public ResponseEntity<EntityModel<Notificacion>> obtenerNotificacionPorId(@PathVariable Long id) {
        return notificacionService.obtenerNotificacionPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar notificaciones de un usuario",
            description = "Devuelve todas las notificaciones asociadas al usuario indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificaciones obtenidas")
    })
    @PreAuthorize("@acceso.esAdminOMismoUsuario(#usuarioId)")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarNotificacionesPorUsuario(
            @PathVariable Long usuarioId) {
        List<Notificacion> notificaciones = notificacionService.listarNotificacionesPorUsuario(usuarioId);
        Link self = linkTo(methodOn(NotificacionController.class)
                .listarNotificacionesPorUsuario(usuarioId)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(notificaciones, self));
    }

    @GetMapping("/usuario/{usuarioId}/no-leidas")
    @Operation(summary = "Listar notificaciones no leídas",
            description = "Devuelve las notificaciones no leídas del usuario indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notificaciones no leídas obtenidas")
    })
    @PreAuthorize("@acceso.esAdminOMismoUsuario(#usuarioId)")
    public ResponseEntity<CollectionModel<EntityModel<Notificacion>>> listarNotificacionesNoLeidas(
            @PathVariable Long usuarioId) {
        List<Notificacion> notificaciones = notificacionService.listarNotificacionesNoLeidas(usuarioId);
        Link self = linkTo(methodOn(NotificacionController.class)
                .listarNotificacionesNoLeidas(usuarioId)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(notificaciones, self));
    }

    @PutMapping("/{id}/leida")
    @Operation(summary = "Marcar una notificación como leída",
            description = "Marca como leída la notificación identificada.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Notificación marcada como leída")
    })
    @PreAuthorize("@acceso.puedeAccederANotificacion(#id)")
    public ResponseEntity<Void> marcarComoLeida(@PathVariable Long id) {
        notificacionService.marcarComoLeida(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar una notificación",
            description = "Elimina la notificación identificada por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Notificación eliminada")
    })
    @PreAuthorize("@acceso.puedeAccederANotificacion(#id)")
    public ResponseEntity<Void> eliminarNotificacion(@PathVariable Long id) {
        notificacionService.eliminarNotificacion(id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<Notificacion> toModel(Notificacion notificacion) {
        EntityModel<Notificacion> model = EntityModel.of(notificacion);
        model.add(linkTo(methodOn(NotificacionController.class)
                .obtenerNotificacionPorId(notificacion.getId())).withSelfRel());
        if (notificacion.getUsuario() != null) {
            Long usuarioId = notificacion.getUsuario().getId();
            model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuarioId)).withRel("usuario"));
            model.add(linkTo(methodOn(NotificacionController.class)
                    .listarNotificacionesPorUsuario(usuarioId)).withRel("notificaciones"));
            model.add(linkTo(methodOn(NotificacionController.class)
                    .listarNotificacionesNoLeidas(usuarioId)).withRel("no-leidas"));
        }
        return model;
    }

    private CollectionModel<EntityModel<Notificacion>> toCollectionModel(
            List<Notificacion> notificaciones, Link self) {
        return CollectionModel.of(notificaciones.stream().map(this::toModel).toList(), self);
    }
}
