package cl.stockscan.reportes;

import jakarta.persistence.*;

@Entity
@Table(name = "reportes")
public class Reporte {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String fecha;
    private int unidades;
    private int productos;
    private int tiendas;
    protected Reporte() {}
    public Reporte(String fecha, int unidades, int productos, int tiendas) {
        this.fecha = fecha; this.unidades = unidades; this.productos = productos; this.tiendas = tiendas;
    }
    public Long getId() { return id; }
    public String getFecha() { return fecha; }
    public int getUnidades() { return unidades; }
    public int getProductos() { return productos; }
    public int getTiendas() { return tiendas; }
}
