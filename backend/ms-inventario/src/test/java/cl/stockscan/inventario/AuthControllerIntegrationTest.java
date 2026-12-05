package cl.stockscan.inventario;

import cl.stockscan.inventario.AuthDto.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifica el contrato HTTP real de registro, login, perfil y recuperación. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth_http_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String registrar(String username) throws Exception {
        String body = json.writeValueAsString(new RegistroRequest(
                "Usuario HTTP", username, username + "@example.test", "ClaveSegura-123"
        ));
        String response = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("OPERADOR"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }

    @Test
    void registroLoginYPerfilFuncionanPorHttp() throws Exception {
        String username = "http-" + System.nanoTime();
        String token = registrar(username);

        mvc.perform(get("/api/auth/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.rol").value("OPERADOR"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new LoginRequest(username, "ClaveSegura-123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void endpointsProtegidosRechazanSesionesAusentes() throws Exception {
        mvc.perform(get("/api/auth/profile")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/auth/profile").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new PerfilRequest(
                                "Nombre Nuevo", "nuevo@example.test", "", ""
                        ))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicadosSeRechazanConConflictoHttp() throws Exception {
        String username = "duplicado-" + System.nanoTime();
        registrar(username);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new RegistroRequest(
                                "Otro usuario", username, "otro-" + username + "@example.test", "ClaveSegura-123"
                        ))))
                .andExpect(status().isConflict());
    }

    @Test
    void recuperacionCambiaClaveYRevocaTokenAnterior() throws Exception {
        String username = "reset-http-" + System.nanoTime();
        String token = registrar(username);
        String response = mvc.perform(post("/api/auth/recovery/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new RecuperacionRequest(username))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoDemo").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String codigo = json.readTree(response).get("codigoDemo").asText();

        mvc.perform(post("/api/auth/recovery/reset").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new RestablecerRequest(
                                username, codigo, "ClaveNueva-123"
                        ))))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/auth/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new LoginRequest(username, "ClaveNueva-123"))))
                .andExpect(status().isOk());
    }
    private String loginDemo(String username) throws Exception {
        String body = json.writeValueAsString(new LoginRequest(username, "Demo-2026"));
        String response = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("token").asText();
    }

    @Test
    void putInventarioAplicaPermisosPorRolEnServidor() throws Exception {
        String operador = loginDemo("OP-007");
        String snapshot = mvc.perform(get("/api/inventario"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var catalogoAlterado = (ObjectNode) json.readTree(snapshot);
        ((ObjectNode) catalogoAlterado.path("datos").path("productos").get(0))
                .put("nombre", "Catálogo alterado por operador");
        mvc.perform(put("/api/inventario").header("Authorization", "Bearer " + operador)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(catalogoAlterado)))
                .andExpect(status().isForbidden());

        String bodega = loginDemo("EB-001");
        var stockAlterado = (ObjectNode) json.readTree(snapshot);
        ((ObjectNode) stockAlterado.path("datos").path("existencias").get(0)).put("cantidad", 999);
        mvc.perform(put("/api/inventario").header("Authorization", "Bearer " + bodega)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(stockAlterado)))
                .andExpect(status().isForbidden());

        String traslados = loginDemo("ET-001");
        mvc.perform(put("/api/inventario").header("Authorization", "Bearer " + traslados)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(stockAlterado)))
                .andExpect(status().isForbidden());
    }

    @Test
    void encargadoDeTrasladosPuedeGuardarSoloUnParDeMovimientosCoherente() throws Exception {
        String token = loginDemo("ET-001");
        var estado = (ObjectNode) json.readTree(mvc.perform(get("/api/inventario"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var existencias = estado.path("datos").path("existencias");
        for (var item : existencias) {
            if ("T-01".equals(item.path("tiendaId").asText()) && "P-001".equals(item.path("codigoInterno").asText()))
                ((ObjectNode) item).put("cantidad", 5);
            if ("T-02".equals(item.path("tiendaId").asText()) && "P-001".equals(item.path("codigoInterno").asText()))
                ((ObjectNode) item).put("cantidad", 39);
        }
        var movimientos = (com.fasterxml.jackson.databind.node.ArrayNode) estado.path("datos").path("movimientos");
        movimientos.add(json.createObjectNode().put("id", 1).put("tiendaId", "T-01")
                .put("productoId", "P-001").put("tipo", "SALIDA").put("cantidad", -3)
                .put("anterior", 8).put("nuevo", 5).put("usuario", "ET-001")
                .put("fechaUtc", "2026-12-05T00:00:00Z")
                .put("motivo", "TR-0001 · Traslado: salida a Tienda Centro"));
        movimientos.add(json.createObjectNode().put("id", 2).put("tiendaId", "T-02")
                .put("productoId", "P-001").put("tipo", "ENTRADA").put("cantidad", 3)
                .put("anterior", 36).put("nuevo", 39).put("usuario", "ET-001")
                .put("fechaUtc", "2026-12-05T00:00:00Z")
                .put("motivo", "TR-0001 · Traslado: recepción desde Tienda Norte"));

        mvc.perform(put("/api/inventario").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(estado)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.datos.existencias[0].cantidad").exists());
    }


    @Test
    void gerenciaSoloPuedeCambiarEstadoDeTienda() throws Exception {
        String token = loginDemo("GE-001");
        String snapshot = mvc.perform(get("/api/inventario"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        var stockAlterado = (ObjectNode) json.readTree(snapshot);
        ((ObjectNode) stockAlterado.path("datos").path("existencias").get(0)).put("cantidad", 999);
        mvc.perform(put("/api/inventario").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(stockAlterado)))
                .andExpect(status().isForbidden());

        var estado = (ObjectNode) json.readTree(snapshot);
        ObjectNode tienda = tiendaEn(estado, "T-04");
        boolean habilitadaOriginal = tienda.path("habilitada").asBoolean();
        tienda.put("habilitada", !habilitadaOriginal);
        String actualizado = mvc.perform(put("/api/inventario").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(estado)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        var restaurar = (ObjectNode) json.readTree(actualizado);
        tiendaEn(restaurar, "T-04").put("habilitada", habilitadaOriginal);
        mvc.perform(put("/api/inventario").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(restaurar)))
                .andExpect(status().isOk());
    }

    private ObjectNode tiendaEn(ObjectNode estado, String id) {
        for (var tienda : estado.path("datos").path("tiendas")) {
            if (id.equals(tienda.path("id").asText())) return (ObjectNode) tienda;
        }
        throw new IllegalArgumentException("No existe la tienda " + id);
    }

}
