package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.service.VentaService;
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
@RequestMapping("/api/ventas")
@Tag(name = "Ventas", description = "Registro y consulta de ventas. Las representaciones con contenido enlazan con el usuario y los productos asociados.")
@SecurityRequirement(name = "bearerAuth")
public class VentaController {

    @Autowired
    private VentaService ventaService;

    @PostMapping
    @Operation(summary = "Registrar una venta",
            description = "Registra una venta para un usuario usando los identificadores de los productos.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Venta registrada")
    })
    @PreAuthorize("@acceso.esAdminOMismoUsuario(#usuarioId)")
    public ResponseEntity<EntityModel<Venta>> realizarVenta(
            @RequestParam Long usuarioId,
            @RequestBody List<Long> productosIds) {
        Venta nuevaVenta = ventaService.realizarVenta(usuarioId, productosIds);
        EntityModel<Venta> modelo = toModel(nuevaVenta);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una venta por ID", description = "Devuelve la venta identificada por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Venta encontrada"),
            @ApiResponse(responseCode = "404", description = "Venta no encontrada")
    })
    @PreAuthorize("@acceso.puedeAccederAVenta(#id)")
    public ResponseEntity<EntityModel<Venta>> obtenerVentaPorId(@PathVariable Long id) {
        return ventaService.obtenerVentaPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Listar ventas de un usuario",
            description = "Devuelve las ventas asociadas al usuario indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ventas del usuario obtenidas")
    })
    @PreAuthorize("@acceso.esAdminOMismoUsuario(#usuarioId)")
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarVentasPorUsuario(
            @PathVariable Long usuarioId) {
        List<Venta> ventas = ventaService.listarVentasPorUsuario(usuarioId);
        Link self = linkTo(methodOn(VentaController.class).listarVentasPorUsuario(usuarioId)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(ventas, self));
    }

    @GetMapping
    @Operation(summary = "Listar todas las ventas", description = "Devuelve todas las ventas registradas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ventas obtenidas")
    })
    public ResponseEntity<CollectionModel<EntityModel<Venta>>> listarTodasLasVentas() {
        List<Venta> ventas = ventaService.listarTodasLasVentas();
        Link self = linkTo(methodOn(VentaController.class).listarTodasLasVentas()).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(ventas, self));
    }

    private EntityModel<Venta> toModel(Venta venta) {
        EntityModel<Venta> model = EntityModel.of(venta);
        model.add(linkTo(methodOn(VentaController.class).obtenerVentaPorId(venta.getId())).withSelfRel());
        if (venta.getUsuario() != null) {
            model.add(linkTo(methodOn(UsuarioController.class)
                    .obtenerUsuarioPorId(venta.getUsuario().getId())).withRel("usuario"));
        }
        if (venta.getProductos() != null) {
            venta.getProductos().stream()
                    .filter(producto -> producto.getId() != null)
                    .forEach(producto -> model.add(linkTo(methodOn(ProductoController.class)
                            .obtenerProductoPorId(producto.getId())).withRel("productos")));
        }
        return model;
    }

    private CollectionModel<EntityModel<Venta>> toCollectionModel(List<Venta> ventas, Link self) {
        return CollectionModel.of(ventas.stream().map(this::toModel).toList(), self);
    }
}
