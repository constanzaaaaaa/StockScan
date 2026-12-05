package cl.stockscan.inventario;

import cl.stockscan.inventario.InventarioDto.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.util.function.Function;

@Service
public class InventarioService implements CommandLineRunner {
    private final InventarioRepository repo;
    private final ObjectMapper mapper;
    public InventarioService(InventarioRepository repo, ObjectMapper mapper) { this.repo = repo; this.mapper = mapper; }

    @Override public void run(String... args) throws Exception {
        if (!repo.existsById(1L)) {
            try (var input = new ClassPathResource("inventario-demo.json").getInputStream()) {
                Datos demo = mapper.readValue(input, Datos.class);
                validar(demo);
                repo.saveAndFlush(new InventarioEntity(1L, mapper.writeValueAsString(demo)));
            }
        }
    }

    private InventarioEntity entidad() { return repo.findById(1L).orElseThrow(); }
    private Datos leer(InventarioEntity e) {
        try { return mapper.readValue(e.getDatos(), Datos.class); }
        catch (Exception ex) { throw new IllegalStateException("Inventario ilegible", ex); }
    }
    @Transactional(readOnly = true)
    public Estado obtener() { var e = entidad(); return new Estado(e.getVersion(), leer(e)); }

    private void verificarVersion(InventarioEntity e, Long version) {
        if (!Objects.equals(e.getVersion(), version)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Inventario modificado; recarga");
    }
    private Estado persistir(InventarioEntity e, Datos datos) {
        validar(datos);
        try { e.setDatos(mapper.writeValueAsString(datos)); }
        catch (Exception ex) { throw new IllegalStateException(ex); }
        repo.saveAndFlush(e);
        return new Estado(e.getVersion(), datos);
    }
    @Transactional public Estado guardar(Estado solicitud) {
        var e = entidad(); verificarVersion(e, solicitud.version());
        return persistir(e, solicitud.datos());
    }
    @Transactional public Estado crear(CambioProducto cambio) {
        var e = entidad(); verificarVersion(e, cambio.version());
        var datos = leer(e); var p = cambio.producto();
        if (p == null || datos.productos().stream().anyMatch(x -> x.codigoInterno().equals(p.codigoInterno()))) error("Código interno existente o inválido");
        var lista = new ArrayList<>(datos.productos()); lista.add(p);
        return persistir(e, datos.conCatalogo(lista, datos.existencias()));
    }
    @Transactional public Estado editar(String id, CambioProducto cambio) {
        var e = entidad(); verificarVersion(e, cambio.version());
        var datos = leer(e);
        if (cambio.producto() == null || !id.equals(cambio.producto().codigoInterno())) error("Código interno no coincide");
        if (datos.productos().stream().noneMatch(p -> p.codigoInterno().equals(id))) noExiste();
        var lista = datos.productos().stream().map(p -> p.codigoInterno().equals(id) ? cambio.producto() : p).toList();
        return persistir(e, datos.conCatalogo(lista, datos.existencias()));
    }
    @Transactional public Estado eliminar(String id, Long version) {
        var e = entidad(); verificarVersion(e, version);
        var datos = leer(e);
        if (datos.productos().stream().noneMatch(p -> p.codigoInterno().equals(id))) noExiste();
        if (datos.existencias().stream().anyMatch(x -> x.codigoInterno().equals(id) && x.cantidad() != 0) ||
            datos.movimientos().stream().anyMatch(x -> x.productoId().equals(id)) ||
            datos.alertas().stream().anyMatch(x -> x.productoId().equals(id))) error("Producto con stock o historial");
        return persistir(e, datos.conCatalogo(
            datos.productos().stream().filter(p -> !p.codigoInterno().equals(id)).toList(),
            datos.existencias().stream().filter(x -> !x.codigoInterno().equals(id)).toList()));
    }

    private static void noExiste() { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"); }
    private static void error(String mensaje) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje); }
    private static boolean vacio(String s) { return s == null || s.isBlank(); }
    private static <T,K> Set<K> unicos(List<T> lista, Function<T,K> clave) {
        Set<K> ids = new HashSet<>();
        for (T item : lista) if (item == null || !ids.add(clave.apply(item))) error("Registros duplicados o nulos");
        return ids;
    }
    static void validar(Datos d) {
        if (d == null || d.tiendas() == null || d.productos() == null || d.existencias() == null || d.movimientos() == null || d.alertas() == null) error("Inventario incompleto");
        var tiendas = unicos(d.tiendas(), Tienda::id);
        var productos = unicos(d.productos(), Producto::codigoInterno);
        unicos(d.productos(), Producto::codigoBarras);
        for (var t : d.tiendas()) if (vacio(t.id()) || vacio(t.nombre()) || vacio(t.bodega())) error("Tienda inválida");
        for (var p : d.productos()) {
            if (vacio(p.codigoInterno()) || vacio(p.codigoBarras()) || !p.codigoBarras().matches("[0-9]+") ||
                vacio(p.nombre()) || p.nombre().trim().length() < 3 || vacio(p.categoria()) || p.stockMinimo() < 0) error("Producto inválido");
        }
        unicos(d.existencias(), x -> Arrays.asList(x.tiendaId(), x.codigoInterno()));
        for (var x : d.existencias()) if (!tiendas.contains(x.tiendaId()) || !productos.contains(x.codigoInterno()) || x.cantidad() < 0) error("Existencia inválida");
        unicos(d.movimientos(), Movimiento::id);
        for (var m : d.movimientos()) if (!tiendas.contains(m.tiendaId()) || !productos.contains(m.productoId()) || m.anterior() < 0 || m.nuevo() < 0 || (long)m.nuevo() - m.anterior() != m.cantidad()) error("Movimiento inválido");
        unicos(d.alertas(), Alerta::id);
        for (var a : d.alertas()) if (!tiendas.contains(a.tiendaId()) || !productos.contains(a.productoId())) error("Alerta inválida");
    }
}
