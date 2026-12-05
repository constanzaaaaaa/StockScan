package cl.stockscan.inventario;

import cl.stockscan.inventario.InventarioDto.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.dao.OptimisticLockingFailureException;
import java.util.List;

/**
 * API de inventario. Las lecturas de datos ficticios son públicas para permitir
 * mostrar la pantalla de acceso; las escrituras requieren una sesión válida.
 */
@RestController
@RequestMapping("/api")
public class InventarioController {
    private final InventarioService servicio;
    private final AuthService auth;

    public InventarioController(InventarioService servicio, AuthService auth) {
        this.servicio = servicio;
        this.auth = auth;
    }

    @GetMapping("/inventario")
    public Estado inventario() { return servicio.obtener(); }

    @PutMapping("/inventario")
    public Estado guardar(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Estado estado) {
        auth.requerirRoles(authorization, "OPERADOR", "BODEGA", "GERENCIAL", "TRASLADOS");
        return servicio.guardar(estado);
    }

    @GetMapping("/productos")
    public List<Producto> productos() { return servicio.obtener().datos().productos(); }

    @PostMapping("/productos")
    @ResponseStatus(HttpStatus.CREATED)
    public Estado crear(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody CambioProducto cambio) {
        auth.requerirRoles(authorization, "GERENCIAL");
        return servicio.crear(cambio);
    }

    @PutMapping("/productos/{id}")
    public Estado editar(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String id,
            @RequestBody CambioProducto cambio) {
        auth.requerirRoles(authorization, "GERENCIAL");
        return servicio.editar(id, cambio);
    }

    @DeleteMapping("/productos/{id}")
    public Estado eliminar(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String id,
            @RequestParam Long version) {
        auth.requerirRoles(authorization, "GERENCIAL");
        return servicio.eliminar(id, version);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String conflicto() { return "Inventario modificado; recarga"; }
}
