package cl.stockscan.inventario;

import jakarta.persistence.*;

/** Instantánea transaccional de catálogo, stock, tiendas, movimientos y alertas. */
@Entity
@Table(name = "inventario")
public class InventarioEntity {
    @Id private Long id;
    @Version private Long version;
    @Lob @Column(nullable = false) private String datos;
    protected InventarioEntity() {}
    public InventarioEntity(Long id, String datos) { this.id = id; this.datos = datos; }
    public Long getVersion() { return version; }
    public String getDatos() { return datos; }
    public void setDatos(String datos) { this.datos = datos; }
}
