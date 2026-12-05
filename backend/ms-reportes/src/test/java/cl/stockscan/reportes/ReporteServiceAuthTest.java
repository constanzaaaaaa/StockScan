package cl.stockscan.reportes;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class ReporteServiceAuthTest {
    @Test
    void rechazaAccesoSinTokenAntesDeConsultarLaBase() {
        ReporteRepository repo = mock(ReporteRepository.class);
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ReporteService service = new ReporteService(repo, "http://inventario.test", builder);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.listar(null));

        assertEquals(HttpStatus.UNAUTHORIZED.value(), error.getStatusCode().value());
        verifyNoInteractions(repo);
        server.verify();
    }

    @Test
    void rechazaOperadorAunqueTengaUnaSesionValida() {
        ReporteRepository repo = mock(ReporteRepository.class);
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ReporteService service = new ReporteService(repo, "http://inventario.test", builder);
        server.expect(requestTo("http://inventario.test/api/auth/profile"))
                .andExpect(header("Authorization", "Bearer token-operador"))
                .andRespond(withSuccess("{\"rol\":\"OPERADOR\"}", MediaType.APPLICATION_JSON));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.listar("Bearer token-operador"));

        assertEquals(HttpStatus.FORBIDDEN.value(), error.getStatusCode().value());
        verifyNoInteractions(repo);
        server.verify();
    }

    @Test
    void gerenciaPuedeConsultarElHistorial() {
        ReporteRepository repo = mock(ReporteRepository.class);
        when(repo.findAllByOrderByIdDesc()).thenReturn(List.of());
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ReporteService service = new ReporteService(repo, "http://inventario.test", builder);
        server.expect(requestTo("http://inventario.test/api/auth/profile"))
                .andExpect(header("Authorization", "Bearer token-gerencia"))
                .andRespond(withSuccess("{\"rol\":\"GERENCIAL\"}", MediaType.APPLICATION_JSON));

        assertTrue(service.listar("Bearer token-gerencia").isEmpty());

        verify(repo).findAllByOrderByIdDesc();
        server.verify();
    }

    @Test
    void rechazaTokenRevocadoPorElServicioDeInventario() {
        ReporteRepository repo = mock(ReporteRepository.class);
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ReporteService service = new ReporteService(repo, "http://inventario.test", builder);
        server.expect(requestTo("http://inventario.test/api/auth/profile"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.listar("Bearer token-revocado"));

        assertEquals(HttpStatus.UNAUTHORIZED.value(), error.getStatusCode().value());
        verifyNoInteractions(repo);
        server.verify();
    }
}
