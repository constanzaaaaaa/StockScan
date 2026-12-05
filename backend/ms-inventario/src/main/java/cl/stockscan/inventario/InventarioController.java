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
        UsuarioEntity actor = auth.requerirRoles(authorization, "OPERADOR", "BODEGA", "GERENCIAL", "TRASLADOS");
        Datos anterior = servicio.obtener().datos();
        Datos nuevo = estado == null ? null : estado.datos();
        if (nuevo == null) throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Inventario incompleto");
        InventarioService.validar(nuevo);
        validarPermisoInventario(actor, anterior, nuevo);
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
    /**
     * La UI no es una barrera de seguridad: cada rol se valida también sobre el snapshot recibido.
     * Las reglas se limitan a las operaciones que StockScan implementa actualmente.
     */
    private static void validarPermisoInventario(UsuarioEntity actor, Datos anterior, Datos nuevo) {
        if (nuevo == null) throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Inventario incompleto");
        String rol = actor.getRol();
        if ("GERENCIAL".equals(rol)) return;

        if ("OPERADOR".equals(rol)) {
            if (!anterior.tiendas().equals(nuevo.tiendas()) ||
                    !anterior.productos().equals(nuevo.productos()) ||
                    !nuevo.movimientos().containsAll(anterior.movimientos()) ||
                    !nuevo.alertas().containsAll(anterior.alertas())) denegar();
            var movimientosNuevos = nuevo.movimientos().stream()
                    .filter(m -> !anterior.movimientos().contains(m)).toList();
            for (var m : movimientosNuevos) {
                if (!actor.getUsername().equals(m.usuario()) || m.cantidad() == 0 ||
                        !List.of("ENTRADA", "SALIDA", "AJUSTE", "CONTEO").contains(m.tipo())) denegar();
            }
            var alertasNuevas = nuevo.alertas().stream()
                    .filter(a -> anterior.alertas().stream().noneMatch(old -> old.id() == a.id())).toList();
            for (var a : alertasNuevas) {
                if (!actor.getUsername().equals(a.usuario()) || !"DESCALCE".equals(a.tipo())) denegar();
            }
            validarStockConMovimientos(anterior, nuevo, movimientosNuevos);
            return;
        }

        if ("BODEGA".equals(rol)) {
            if (!anterior.tiendas().equals(nuevo.tiendas()) ||
                    !anterior.productos().equals(nuevo.productos()) ||
                    !anterior.existencias().equals(nuevo.existencias()) ||
                    !anterior.movimientos().equals(nuevo.movimientos())) denegar();
            for (var old : anterior.alertas()) {
                var actual = nuevo.alertas().stream().filter(a -> a.id() == old.id()).findFirst().orElse(null);
                if (actual == null) denegar();
                boolean sinCambios = old.equals(actual);
                boolean soloResolver = !old.resuelta() && actual.resuelta() &&
                        old.tiendaId().equals(actual.tiendaId()) &&
                        old.productoId().equals(actual.productoId()) &&
                        old.tipo().equals(actual.tipo()) &&
                        old.descripcion().equals(actual.descripcion()) &&
                        old.usuario().equals(actual.usuario()) &&
                        old.fechaUtc().equals(actual.fechaUtc());
                if (!sinCambios && !soloResolver) denegar();
            }
            for (var a : nuevo.alertas()) {
                boolean existente = anterior.alertas().stream().anyMatch(old -> old.id() == a.id());
                if (!existente && (!actor.getUsername().equals(a.usuario()) || !"REPOSICION".equals(a.tipo()))) denegar();
            }
            return;
        }

        if ("TRASLADOS".equals(rol)) {
            if (!anterior.tiendas().equals(nuevo.tiendas()) ||
                    !anterior.productos().equals(nuevo.productos()) ||
                    !anterior.alertas().equals(nuevo.alertas()) ||
                    !nuevo.movimientos().containsAll(anterior.movimientos())) denegar();
            var movimientosNuevos = nuevo.movimientos().stream()
                    .filter(m -> !anterior.movimientos().contains(m)).toList();
            if (movimientosNuevos.size() != 2) denegar();
            var salida = movimientosNuevos.stream().filter(m -> "SALIDA".equals(m.tipo())).findFirst().orElse(null);
            var entrada = movimientosNuevos.stream().filter(m -> "ENTRADA".equals(m.tipo())).findFirst().orElse(null);
            if (salida == null || entrada == null ||
                    !actor.getUsername().equals(salida.usuario()) ||
                    !actor.getUsername().equals(entrada.usuario()) ||
                    !salida.productoId().equals(entrada.productoId()) ||
                    salida.tiendaId().equals(entrada.tiendaId()) ||
                    salida.cantidad() >= 0 || entrada.cantidad() <= 0 ||
                    salida.cantidad() + entrada.cantidad() != 0 ||
                    !salida.fechaUtc().equals(entrada.fechaUtc()) ||
                    !salida.motivo().startsWith("TR-") || !entrada.motivo().startsWith("TR-") ||
                    !salida.motivo().split(" · ", 2)[0].equals(entrada.motivo().split(" · ", 2)[0])) denegar();
            validarStockConMovimientos(anterior, nuevo, movimientosNuevos);
            return;
        }
        denegar();
    }

    private static void validarStockConMovimientos(Datos anterior, Datos nuevo, List<Movimiento> movimientos) {
        if (anterior.existencias().size() != nuevo.existencias().size()) denegar();
        for (var old : anterior.existencias()) {
            var actual = nuevo.existencias().stream()
                    .filter(x -> x.tiendaId().equals(old.tiendaId()) &&
                            x.codigoInterno().equals(old.codigoInterno())).findFirst().orElse(null);
            if (actual == null) denegar();
            if (actual.cantidad() != old.cantidad()) {
                boolean respaldado = movimientos.stream().anyMatch(m ->
                        m.tiendaId().equals(old.tiendaId()) &&
                        m.productoId().equals(old.codigoInterno()) &&
                        m.anterior() == old.cantidad() &&
                        m.nuevo() == actual.cantidad() &&
                        m.cantidad() == actual.cantidad() - old.cantidad());
                if (!respaldado) denegar();
            }
        }
    }

    private static void denegar() {
        throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.FORBIDDEN, "Tu perfil no puede modificar estos datos del inventario");
    }

}
