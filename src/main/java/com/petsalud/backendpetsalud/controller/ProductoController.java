package com.petsalud.backendpetsalud.controller;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.service.ProductoService;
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
import org.springframework.web.bind.annotation.*;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping("/api/productos")
@Tag(name = "Productos", description = "Administración y consulta del catálogo. Las representaciones con contenido enlazan con el producto y la colección.")
@SecurityRequirement(name = "bearerAuth")
public class ProductoController {

    @Autowired
    private ProductoService productoService;

    @PostMapping
    @Operation(summary = "Crear un producto", description = "Agrega un producto al catálogo.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado")
    })
    public ResponseEntity<EntityModel<Producto>> agregarProducto(@RequestBody Producto producto) {
        Producto nuevoProducto = productoService.agregarProducto(producto);
        EntityModel<Producto> modelo = toModel(nuevoProducto);
        return ResponseEntity.created(modelo.getRequiredLink(IanaLinkRelations.SELF).toUri()).body(modelo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un producto por ID", description = "Devuelve el producto identificado por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    public ResponseEntity<EntityModel<Producto>> obtenerProductoPorId(@PathVariable Long id) {
        return productoService.obtenerProductoPorId(id)
                .map(this::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un producto", description = "Actualiza los datos del producto identificado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado")
    })
    public ResponseEntity<EntityModel<Producto>> actualizarProducto(
            @PathVariable Long id, @RequestBody Producto producto) {
        Producto productoActualizado = productoService.actualizarProducto(id, producto);
        return ResponseEntity.ok(toModel(productoActualizado));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un producto", description = "Elimina el producto identificado por su ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado")
    })
    public ResponseEntity<Void> eliminarProducto(@PathVariable Long id) {
        productoService.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "Listar productos", description = "Devuelve todos los productos disponibles.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos obtenidos")
    })
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductos() {
        List<Producto> productos = productoService.listarProductos();
        Link self = linkTo(methodOn(ProductoController.class).listarProductos()).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(productos, self));
    }

    @GetMapping("/categoria")
    @Operation(summary = "Listar productos por categoría", description = "Filtra los productos por categoría.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos de la categoría obtenidos")
    })
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosPorCategoria(
            @RequestParam String categoria) {
        List<Producto> productos = productoService.listarProductosPorCategoria(categoria);
        Link self = linkTo(methodOn(ProductoController.class)
                .listarProductosPorCategoria(categoria)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(productos, self));
    }

    @GetMapping("/stock-bajo")
    @Operation(summary = "Listar productos con stock bajo",
            description = "Devuelve los productos cuya cantidad disponible es inferior al umbral indicado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos con stock bajo obtenidos")
    })
    public ResponseEntity<CollectionModel<EntityModel<Producto>>> listarProductosConStockBajo(
            @RequestParam Integer cantidad) {
        List<Producto> productos = productoService.listarProductosConStockBajo(cantidad);
        Link self = linkTo(methodOn(ProductoController.class)
                .listarProductosConStockBajo(cantidad)).withSelfRel();
        return ResponseEntity.ok(toCollectionModel(productos, self));
    }

    private EntityModel<Producto> toModel(Producto producto) {
        EntityModel<Producto> model = EntityModel.of(producto);
        model.add(linkTo(methodOn(ProductoController.class)
                .obtenerProductoPorId(producto.getId())).withSelfRel());
        model.add(linkTo(methodOn(ProductoController.class).listarProductos()).withRel("productos"));
        return model;
    }

    private CollectionModel<EntityModel<Producto>> toCollectionModel(List<Producto> productos, Link self) {
        return CollectionModel.of(productos.stream().map(this::toModel).toList(), self);
    }
}
