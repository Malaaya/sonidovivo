package com.duoc.sonidovivo;

import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.sonidovivo.dto.BoletaRequest;
import com.duoc.sonidovivo.dto.DetalleBoletaRequest;
import com.duoc.sonidovivo.model.Categoria;
import com.duoc.sonidovivo.model.Producto;
import com.duoc.sonidovivo.model.Rol;
import com.duoc.sonidovivo.model.Usuario;
import com.duoc.sonidovivo.repository.CategoriaRepository;
import com.duoc.sonidovivo.repository.BoletaRepository;
import com.duoc.sonidovivo.repository.ProductoRepository;
import com.duoc.sonidovivo.repository.UsuarioRepository;
import com.duoc.sonidovivo.service.BoletaService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BoletaServiceTest {

    @Autowired
    private BoletaService boletaService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private BoletaRepository boletaRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Test
    void crearBoletaDescuentaStockYCalculaTotal() {
        Categoria categoria = new Categoria();
        categoria.setNombre("Guitarras");
        categoria.setSlug("guitarras");
        categoriaRepository.save(categoria);

        Producto guitarra = new Producto();
        guitarra.setCodigo("GTR-001");
        guitarra.setNombre("Guitarra Test");
        guitarra.setMarca("Marca Test");
        guitarra.setModelo("Modelo A");
        guitarra.setDescripcion("Descripcion");
        guitarra.setPrecio(200000);
        guitarra.setStock(5);
        guitarra.setCategoria(categoria);
        productoRepository.save(guitarra);

        Usuario cliente = new Usuario();
        cliente.setRun("11111111-1");
        cliente.setNombre("Cliente Test");
        cliente.setEmail("cliente.test@sonidovivo.cl");
        cliente.setPassword("123456");
        cliente.setRol(Rol.CLIENTE);
        usuarioRepository.save(cliente);

        BoletaRequest request = new BoletaRequest(List.of(
                new DetalleBoletaRequest(guitarra.getId(), 2)
        ));

        var respuesta = boletaService.crear(request, cliente);

        assertThat(respuesta.total()).isEqualTo(400000);
        assertThat(respuesta.items()).hasSize(1);
        assertThat(productoRepository.findById(guitarra.getId()).orElseThrow().getStock()).isEqualTo(3);
    }

    @Test
    void actualizarYAnularBoletaReponenYDescuentanStockYRecalculanTotal() {
        Categoria categoria = new Categoria();
        categoria.setNombre("Percusión");
        categoria.setSlug("percusion");
        categoriaRepository.save(categoria);

        Producto producto = new Producto();
        producto.setCodigo("PER-001");
        producto.setNombre("Batería Test");
        producto.setMarca("Marca Test");
        producto.setPrecio(100000);
        producto.setStock(5);
        producto.setCategoria(categoria);
        productoRepository.save(producto);

        Usuario cliente = new Usuario();
        cliente.setRun("22222222-2");
        cliente.setNombre("Cliente Test");
        cliente.setEmail("cliente.boleta@sonidovivo.cl");
        cliente.setPassword("123456");
        cliente.setRol(Rol.CLIENTE);
        usuarioRepository.save(cliente);

        var creada = boletaService.crear(
                new BoletaRequest(List.of(new DetalleBoletaRequest(producto.getId(), 2))),
                cliente);
        var actualizada = boletaService.actualizar(
                creada.id(),
                new BoletaRequest(List.of(new DetalleBoletaRequest(producto.getId(), 3))));

        assertThat(actualizada.numero()).isEqualTo(creada.numero());
        assertThat(actualizada.total()).isEqualTo(300000);
        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock()).isEqualTo(2);

        boletaService.anular(creada.id());

        assertThat(boletaRepository.findById(creada.id())).isEmpty();
        assertThat(productoRepository.findById(producto.getId()).orElseThrow().getStock()).isEqualTo(5);
    }
}