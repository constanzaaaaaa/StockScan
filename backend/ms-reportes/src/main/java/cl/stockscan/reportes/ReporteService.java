package cl.stockscan.reportes;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;

@Service
public class ReporteService {
    private final ReporteRepository repo;
    private final RestClient cliente;

    public ReporteService(ReporteRepository repo, @Value("${inventario.url}") String url,
                          RestClient.Builder builder) {
        this.repo = repo;
        this.cliente = builder.baseUrl(url).build();
    }

    public List<Reporte> listar(String authorization) {
        requerirGerencia(authorization);
        return repo.findAllByOrderByIdDesc();
    }

    public Reporte generar(String authorization) {
        requerirGerencia(authorization);
        try {
            JsonNode raiz = cliente.get().uri("/api/inventario").retrieve().body(JsonNode.class);
            if (raiz == null || !raiz.has("datos"))
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Inventario no disponible");
            JsonNode datos = raiz.get("datos");
            var activas = new HashSet<String>();
            for (JsonNode t : datos.path("tiendas"))
                if (t.path("habilitada").asBoolean()) activas.add(t.path("id").asText());
            int unidades = 0;
            for (JsonNode x : datos.path("existencias"))
                if (activas.contains(x.path("tiendaId").asText())) unidades += x.path("cantidad").asInt();
            return repo.save(new Reporte(Instant.now().toString(), unidades,
                    datos.path("productos").size(), activas.size()));
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Servicio de inventario no disponible", ex);
        }
    }

    private void requerirGerencia(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() <= 7)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Inicia sesión para consultar reportes");
        try {
            JsonNode perfil = cliente.get().uri("/api/auth/profile")
                    .header("Authorization", authorization)
                    .retrieve().body(JsonNode.class);
            String rol = perfil == null ? "" : perfil.path("rol").asText("");
            if (rol.isBlank())
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión no es válida");
            if (!"GERENCIAL".equals(rol))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo Gerencia puede acceder a reportes");
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == HttpStatus.UNAUTHORIZED.value())
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión no es válida", ex);
            if (status == HttpStatus.FORBIDDEN.value())
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El perfil no puede consultar reportes", ex);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo validar la sesión con inventario", ex);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo validar la sesión con inventario", ex);
        }
    }
}
