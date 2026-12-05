package cl.stockscan.inventario;

import cl.stockscan.inventario.InventarioDto.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.dao.OptimisticLockingFailureException;
import java.util.List;

@RestController
@RequestMapping("/api")
public class InventarioController {
    private final InventarioService servicio;
    public InventarioController(InventarioService servicio) { this.servicio = servicio; }
    @GetMapping("/inventario") public Estado inventario() { return servicio.obtener(); }
    @PutMapping("/inventario") public Estado guardar(@RequestBody Estado estado) { return servicio.guardar(estado); }
    @GetMapping("/productos") public List<Producto> productos() { return servicio.obtener().datos().productos(); }
    @PostMapping("/productos") @ResponseStatus(HttpStatus.CREATED)
    public Estado crear(@RequestBody CambioProducto cambio) { return servicio.crear(cambio); }
    @PutMapping("/productos/{id}") public Estado editar(@PathVariable String id, @RequestBody CambioProducto cambio) { return servicio.editar(id, cambio); }
    @DeleteMapping("/productos/{id}") public Estado eliminar(@PathVariable String id, @RequestParam Long version) { return servicio.eliminar(id, version); }
    @ExceptionHandler(OptimisticLockingFailureException.class) @ResponseStatus(HttpStatus.CONFLICT)
    public String conflicto() { return "Inventario modificado; recarga"; }
}
