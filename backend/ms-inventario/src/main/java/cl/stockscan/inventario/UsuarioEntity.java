package cl.stockscan.inventario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Cuenta persistida en H2. Nunca almacena contraseñas en texto plano. */
@Entity
@Table(name = "usuarios")
public class UsuarioEntity {
    @Id private String id;
    @Column(nullable = false, unique = true, length = 32) private String username;
    @Column(nullable = false, unique = true, length = 160) private String email;
    @Column(nullable = false, length = 100) private String nombre;
    @Column(nullable = false, length = 180) private String claveHash;
    @Column(nullable = false, length = 24) private String rol;
    @Column(length = 180) private String codigoRecuperacionHash;
    private Long recuperacionExpiraEpoch;

    protected UsuarioEntity() {}

    public UsuarioEntity(String id, String username, String email, String nombre, String claveHash, String rol) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.nombre = nombre;
        this.claveHash = claveHash;
        this.rol = rol;
    }

    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getNombre() { return nombre; }
    public String getClaveHash() { return claveHash; }
    public String getRol() { return rol; }
    public String getCodigoRecuperacionHash() { return codigoRecuperacionHash; }
    public Long getRecuperacionExpiraEpoch() { return recuperacionExpiraEpoch; }
    public void setUsername(String value) { username = value; }
    public void setEmail(String value) { email = value; }
    public void setNombre(String value) { nombre = value; }
    public void setClaveHash(String value) { claveHash = value; }
    public void setCodigoRecuperacionHash(String value) { codigoRecuperacionHash = value; }
    public void setRecuperacionExpiraEpoch(Long value) { recuperacionExpiraEpoch = value; }
}
