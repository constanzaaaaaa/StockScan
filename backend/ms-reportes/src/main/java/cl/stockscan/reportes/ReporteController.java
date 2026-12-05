package cl.stockscan.reportes;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.List;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {
    private final ReporteService servicio;
    public ReporteController(ReporteService servicio) { this.servicio = servicio; }
    @GetMapping public List<Reporte> listar() { return servicio.listar(); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Reporte generar() { return servicio.generar(); }
}
