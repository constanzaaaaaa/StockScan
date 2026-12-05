package cl.stockscan.reportes;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;

@Service
public class ReporteService {
    private final ReporteRepository repo;
    private final RestClient cliente;
    public ReporteService(ReporteRepository repo, @Value("${inventario.url}") String url) {
        this.repo = repo;
        this.cliente = RestClient.builder().baseUrl(url).build();
    }
    public List<Reporte> listar() { return repo.findAllByOrderByIdDesc(); }
    public Reporte generar() {
        try {
            JsonNode raiz = cliente.get().uri("/api/inventario").retrieve().body(JsonNode.class);
            if (raiz == null || !raiz.has("datos")) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Inventario no disponible");
            JsonNode datos = raiz.get("datos");
            var activas = new HashSet<String>();
            for (JsonNode t : datos.path("tiendas")) if (t.path("habilitada").asBoolean()) activas.add(t.path("id").asText());
            int unidades = 0;
            for (JsonNode x : datos.path("existencias")) if (activas.contains(x.path("tiendaId").asText())) unidades += x.path("cantidad").asInt();
            return repo.save(new Reporte(Instant.now().toString(), unidades, datos.path("productos").size(), activas.size()));
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Servicio de inventario no disponible", ex);
        }
    }
}
