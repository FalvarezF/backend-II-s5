package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.UsuarioService;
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
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Registro y administración de usuarios. Las representaciones con contenido enlazan con sus mascotas, ventas, recompensas y notificaciones.")
public class UsuarioController {

    @Autowired
    private UsuarioService usuarioService;

    @PostMapping("/registro")
    @Operation(summary = "Registrar un usuario",
            description = "Crea una cuenta de usuario. Este endpoint no requiere autenticación.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuario registrado"),
            @ApiResponse(responseCode = "400", description = "Datos de registro inválidos")
    })
    public ResponseEntity<EntityModel<Usuario>> registrarUsuario(@RequestBody Usuario usuario) {
        Usuario nuevoUsuario = usuarioService.registrarUsuario(usuario);
        EntityModel<Usuario> modelo = toModel(nuevoUsuario);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un usuario por ID", description = "Devuelve el usuario identificado por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "404", description = "Usuario no encontrado")
    })
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@acceso.esAdminOMismoUsuario(#id)")
    public ResponseEntity<EntityModel<Usuario>> obtenerUsuarioPorId(@PathVariable Long id) {
        return usuarioService.obtenerUsuarioPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un usuario", description = "Actualiza los datos del usuario identificado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario actualizado")
    })
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("@acceso.esAdminOMismoUsuario(#id)")
    public ResponseEntity<EntityModel<Usuario>> actualizarUsuario(
            @PathVariable Long id, @RequestBody Usuario usuario) {
        Usuario usuarioActualizado = usuarioService.actualizarUsuario(id, usuario);
        return ResponseEntity.ok(toModel(usuarioActualizado));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un usuario", description = "Elimina el usuario identificado por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuario eliminado")
    })
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> eliminarUsuario(@PathVariable Long id) {
        usuarioService.eliminarUsuario(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "Listar usuarios", description = "Devuelve los usuarios registrados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuarios obtenidos")
    })
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<CollectionModel<EntityModel<Usuario>>> listarUsuarios() {
        List<Usuario> usuarios = usuarioService.listarUsuarios();
        Link self = linkTo(methodOn(UsuarioController.class).listarUsuarios()).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(usuarios, self));
    }

    private EntityModel<Usuario> toModel(Usuario usuario) {
        EntityModel<Usuario> model = EntityModel.of(usuario);
        model.add(linkTo(methodOn(UsuarioController.class).obtenerUsuarioPorId(usuario.getId())).withSelfRel());
        model.add(linkTo(methodOn(MascotaController.class)
                .listarMascotasPorPropietario(usuario.getId())).withRel("mascotas"));
        model.add(linkTo(methodOn(VentaController.class)
                .listarVentasPorUsuario(usuario.getId())).withRel("ventas"));
        model.add(linkTo(methodOn(RecompensaController.class)
                .listarRecompensasPorUsuario(usuario.getId())).withRel("recompensas"));
        model.add(linkTo(methodOn(NotificacionController.class)
                .listarNotificacionesPorUsuario(usuario.getId())).withRel("notificaciones"));
        return model;
    }

    private CollectionModel<EntityModel<Usuario>> toCollectionModel(List<Usuario> usuarios, Link self) {
        return CollectionModel.of(usuarios.stream().map(this::toModel).toList(), self);
    }
}
