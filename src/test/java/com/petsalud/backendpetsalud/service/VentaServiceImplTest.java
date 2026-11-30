package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VentaServiceImplTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private VentaServiceImpl ventaService;

    @Test
    void registraLaVentaConElClienteYLosProductosYDescuentaStock() {
        Usuario cliente = Usuario.builder().id(1L).rol(Rol.CLIENTE).build();
        Producto alimento = Producto.builder()
                .id(10L).nombre("Alimento").precio(new BigDecimal("4500")).stock(3).build();
        Producto collar = Producto.builder()
                .id(11L).nombre("Collar").precio(new BigDecimal("2500")).stock(1).build();
        List<Long> ids = List.of(10L, 11L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(ids)).thenReturn(List.of(alimento, collar));
        when(ventaRepository.save(any(Venta.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        Venta resultado = ventaService.realizarVenta(1L, ids);

        ArgumentCaptor<Venta> captor = ArgumentCaptor.forClass(Venta.class);
        verify(ventaRepository).save(captor.capture());
        Venta guardada = captor.getValue();

        assertSame(guardada, resultado);
        assertSame(cliente, guardada.getUsuario());
        assertEquals(List.of(alimento, collar), guardada.getProductos());
        assertEquals(new BigDecimal("7000"), guardada.getTotal());
        assertNotNull(guardada.getFecha());
        assertEquals(2, alimento.getStock());
        assertEquals(0, collar.getStock());
        verify(productoRepository).save(alimento);
        verify(productoRepository).save(collar);
    }

    @Test
    void rechazaLaVentaCuandoElProductoNoTieneStock() {
        Usuario cliente = Usuario.builder().id(1L).rol(Rol.CLIENTE).build();
        Producto alimento = Producto.builder()
                .id(10L).nombre("Alimento").precio(new BigDecimal("4500")).stock(0).build();
        List<Long> ids = List.of(10L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(ids)).thenReturn(List.of(alimento));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(1L, ids));

        assertEquals("El producto Alimento no tiene stock disponible", error.getMessage());
        assertEquals(0, alimento.getStock());
        verify(productoRepository, never()).save(any(Producto.class));
        verifyNoInteractions(ventaRepository);
    }

    @Test
    void rechazaLaVentaSinDescontarStockDeLosProductosDisponibles() {
        Usuario cliente = Usuario.builder().id(1L).rol(Rol.CLIENTE).build();
        Producto alimento = Producto.builder()
                .id(10L).nombre("Alimento").precio(new BigDecimal("4500")).stock(3).build();
        Producto collar = Producto.builder()
                .id(11L).nombre("Collar").precio(new BigDecimal("2500")).stock(0).build();
        List<Long> ids = List.of(10L, 11L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(ids)).thenReturn(List.of(alimento, collar));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(1L, ids));

        assertEquals("El producto Collar no tiene stock disponible", error.getMessage());
        assertEquals(3, alimento.getStock());
        assertEquals(0, collar.getStock());
        verify(productoRepository, never()).save(any(Producto.class));
        verifyNoInteractions(ventaRepository);
    }

    @Test
    void rechazaLaVentaCuandoElUsuarioNoExiste() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(99L, List.of(10L)));

        assertEquals("Usuario no encontrado", error.getMessage());
        verifyNoInteractions(productoRepository, ventaRepository);
    }

    @Test
    void rechazaLaVentaCuandoFaltaUnProducto() {
        Usuario cliente = Usuario.builder().id(1L).rol(Rol.CLIENTE).build();
        Producto alimento = Producto.builder().id(10L).stock(3).build();
        List<Long> ids = List.of(10L, 99L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(ids)).thenReturn(List.of(alimento));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(1L, ids));

        assertEquals("Algunos productos no fueron encontrados", error.getMessage());
        assertEquals(3, alimento.getStock());
        verify(productoRepository, never()).save(any(Producto.class));
        verifyNoInteractions(ventaRepository);
    }

    @Test
    void obtieneLaVentaCuandoExiste() {
        Venta venta = Venta.builder().id(10L).build();
        when(ventaRepository.findById(10L)).thenReturn(Optional.of(venta));

        assertSame(venta, ventaService.obtenerVentaPorId(10L).orElseThrow());
        verify(ventaRepository).findById(10L);
    }

    @Test
    void devuelveOptionalVacioCuandoLaVentaNoExiste() {
        when(ventaRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals(Optional.empty(), ventaService.obtenerVentaPorId(99L));
        verify(ventaRepository).findById(99L);
    }

    @Test
    void listaLasVentasDelUsuarioSolicitado() {
        Venta venta = Venta.builder().id(10L).build();
        when(ventaRepository.findByUsuarioId(1L)).thenReturn(List.of(venta));

        assertEquals(List.of(venta), ventaService.listarVentasPorUsuario(1L));
        verify(ventaRepository).findByUsuarioId(1L);
    }

    @Test
    void listaTodasLasVentas() {
        Venta primera = Venta.builder().id(10L).build();
        Venta segunda = Venta.builder().id(11L).build();
        when(ventaRepository.findAll()).thenReturn(List.of(primera, segunda));

        assertEquals(List.of(primera, segunda), ventaService.listarTodasLasVentas());
        verify(ventaRepository).findAll();
    }
}