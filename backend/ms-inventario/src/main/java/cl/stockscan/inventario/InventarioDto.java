package cl.stockscan.inventario;

import java.util.List;

public final class InventarioDto {
    private InventarioDto() {}
    public record Tienda(String id, String nombre, String bodega, boolean habilitada) {}
    public record Producto(String codigoInterno, String codigoBarras, String nombre, String categoria, String descripcion, int stockMinimo) {}
    public record Existencia(String tiendaId, String codigoInterno, int cantidad) {}
    public record Movimiento(int id, String tiendaId, String productoId, String tipo, int cantidad, int anterior, int nuevo, String usuario, String fechaUtc, String motivo) {}
    public record Alerta(int id, String tiendaId, String productoId, String tipo, String descripcion, String usuario, String fechaUtc, boolean resuelta) {}
    public record Datos(List<Tienda> tiendas, List<Producto> productos, List<Existencia> existencias, List<Movimiento> movimientos, List<Alerta> alertas) {
        Datos conCatalogo(List<Producto> p, List<Existencia> e) { return new Datos(tiendas, p, e, movimientos, alertas); }
    }
    public record Estado(Long version, Datos datos) {}
    public record CambioProducto(Long version, Producto producto) {}
}
