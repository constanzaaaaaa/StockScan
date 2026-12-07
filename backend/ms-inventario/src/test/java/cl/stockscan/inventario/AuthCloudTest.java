package cl.stockscan.inventario;

import cl.stockscan.inventario.AuthDto.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:auth_cloud_test;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "stockscan.demo.password=Prueba-Cloud-123",
    "stockscan.demo.recovery-enabled=false",
    "stockscan.demo.registration-enabled=false"
})
class AuthCloudTest {
    @Autowired AuthService auth;
    @Test void protegeCuentasDemoEnNube() {
        assertNotNull(auth.ingresar(new LoginRequest("GE-001", "Prueba-Cloud-123")).token());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
            () -> auth.ingresar(new LoginRequest("GE-001", "Demo-2026"))).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
            () -> auth.solicitarRecuperacion(new RecuperacionRequest("GE-001"))).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
            () -> auth.restablecerClave(new RestablecerRequest("GE-001", "123456", "OtraClave-123"))).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
            () -> auth.registrar(new RegistroRequest("Prueba nube", "usuario-nube", "nube@example.test", "OtraClave-123"))).getStatusCode());
    }
}
