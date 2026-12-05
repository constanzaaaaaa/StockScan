package cl.stockscan.inventario;

import cl.stockscan.inventario.InventarioDto.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.dao.OptimisticLockingFailureException;
import java.util.*;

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
        if ("GERENCIAL".equals(rol)) {
            validarCambiosGerenciales(anterior, nuevo);
            return;
        }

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
                boolean respaldadaPorConteo = movimientosNuevos.stream().anyMatch(m ->
                        "CONTEO".equals(m.tipo()) &&
                        Objects.equals(m.tiendaId(), a.tiendaId()) &&
                        Objects.equals(m.productoId(), a.productoId()));
                if (!Objects.equals(actor.getUsername(), a.usuario()) ||
                        !"DESCALCE".equals(a.tipo()) || !respaldadaPorConteo) denegar();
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
                    -((long) salida.cantidad()) != (long) entrada.cantidad() ||
                    !Objects.equals(salida.fechaUtc(), entrada.fechaUtc())) denegar();
            String motivoSalida = Objects.toString(salida.motivo(), "");
            String motivoEntrada = Objects.toString(entrada.motivo(), "");
            String idSalida = motivoSalida.split(" · ", 2)[0];
            String idEntrada = motivoEntrada.split(" · ", 2)[0];
            if (!idSalida.matches("TR-\\d{4}") || !idSalida.equals(idEntrada) ||
                    !motivoSalida.startsWith(idSalida + " · Traslado: salida a ") ||
                    !motivoEntrada.startsWith(idEntrada + " · Traslado: recepción desde ") ||
                    anterior.movimientos().stream().anyMatch(m ->
                            Objects.toString(m.motivo(), "").startsWith(idSalida + " · "))) denegar();
            validarStockConMovimientos(anterior, nuevo, movimientosNuevos);
            return;
        }
        denegar();
    }

    private static void validarCambiosGerenciales(Datos anterior, Datos nuevo) {
        if (!anterior.productos().equals(nuevo.productos()) ||
                !anterior.existencias().equals(nuevo.existencias()) ||
                !anterior.movimientos().equals(nuevo.movimientos()) ||
                !anterior.alertas().equals(nuevo.alertas()) ||
                anterior.tiendas().size() != nuevo.tiendas().size()) denegar();

        // Gerencia cambia el estado de una tienda; el catálogo tiene endpoints CRUD propios.
        for (var vieja : anterior.tiendas()) {
            var actual = nuevo.tiendas().stream()
                    .filter(t -> Objects.equals(t.id(), vieja.id())).findFirst().orElse(null);
            if (actual == null ||
                    !Objects.equals(vieja.nombre(), actual.nombre()) ||
                    !Objects.equals(vieja.bodega(), actual.bodega())) denegar();
        }
    }

    private record CambioStock(Existencia anterior, Existencia nuevo) {}

    private static void validarStockConMovimientos(Datos anterior, Datos nuevo, List<Movimiento> movimientos) {
        if (anterior.existencias().size() != nuevo.existencias().size()) denegar();
        var cambios = new ArrayList<CambioStock>();
        for (var vieja : anterior.existencias()) {
            var actual = nuevo.existencias().stream()
                    .filter(x -> Objects.equals(x.tiendaId(), vieja.tiendaId()) &&
                            Objects.equals(x.codigoInterno(), vieja.codigoInterno()))
                    .findFirst().orElse(null);
            if (actual == null) denegar();
            if (actual.cantidad() != vieja.cantidad()) cambios.add(new CambioStock(vieja, actual));
        }

        // Cada cambio de stock debe tener exactamente un movimiento y viceversa.
        if (cambios.size() != movimientos.size()) denegar();
        for (var cambio : cambios) {
            long delta = (long) cambio.nuevo().cantidad() - cambio.anterior().cantidad();
            long coincidencias = movimientos.stream().filter(m ->
                    Objects.equals(m.tiendaId(), cambio.anterior().tiendaId()) &&
                    Objects.equals(m.productoId(), cambio.anterior().codigoInterno()) &&
                    m.anterior() == cambio.anterior().cantidad() &&
                    m.nuevo() == cambio.nuevo().cantidad() &&
                    (long) m.cantidad() == delta).count();
            if (coincidencias != 1) denegar();
        }
        for (var movimiento : movimientos) {
            boolean corresponde = cambios.stream().anyMatch(c ->
                    Objects.equals(movimiento.tiendaId(), c.anterior().tiendaId()) &&
                    Objects.equals(movimiento.productoId(), c.anterior().codigoInterno()) &&
                    movimiento.anterior() == c.anterior().cantidad() &&
                    movimiento.nuevo() == c.nuevo().cantidad() &&
                    (long) movimiento.cantidad() ==
                            (long) c.nuevo().cantidad() - c.anterior().cantidad());
            if (!corresponde) denegar();
        }
    }

    private static void denegar() {
        throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.FORBIDDEN, "Tu perfil no puede modificar estos datos del inventario");
    }

}
