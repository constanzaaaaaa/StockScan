package cl.stockscan.inventario;

import cl.stockscan.inventario.AuthDto.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AuthServiceTest {
    @Autowired AuthService auth;

    @Test
    void registroCreaCuentaOperadorYLoginEmiteSesion() {
        String usuario = "test-" + System.nanoTime();
        var registrado = auth.registrar(new RegistroRequest(
                "Usuario de prueba", usuario, usuario + "@example.test", "ClaveSegura-123"
        ));
        assertEquals("OPERADOR", registrado.rol());
        assertNotNull(registrado.token());
        assertEquals(registrado.id(), auth.perfil("Bearer " + registrado.token()).id());
    }

    @Test
    void loginRechazaClaveIncorrecta() {
        assertThrows(ResponseStatusException.class,
                () -> auth.ingresar(new LoginRequest("OP-007", "incorrecta")));
    }

    @Test
    void recuperacionUsaCodigoTemporalYRevocaSesiones() {
        String usuario = "reset-" + System.nanoTime();
        var registrado = auth.registrar(new RegistroRequest(
                "Usuario de recuperación", usuario, usuario + "@example.test", "ClaveAnterior-123"
        ));
        var codigo = auth.solicitarRecuperacion(new RecuperacionRequest(usuario));
        assertNotNull(codigo.codigoDemo());
        assertEquals(600, codigo.venceEnSegundos());

        auth.restablecerClave(new RestablecerRequest(usuario, codigo.codigoDemo(), "ClaveNueva-123"));
        assertThrows(ResponseStatusException.class,
                () -> auth.perfil("Bearer " + registrado.token()));
        assertNotNull(auth.ingresar(new LoginRequest(usuario, "ClaveNueva-123")).token());
    }

    @Test
    void perfilNoPermiteCambiarRolYExigeClaveActualParaCambiarClave() {
        String usuario = "perfil-" + System.nanoTime();
        var registrado = auth.registrar(new RegistroRequest(
                "Usuario de perfil", usuario, usuario + "@example.test", "ClaveAnterior-123"
        ));
        String token = "Bearer " + registrado.token();
        assertThrows(ResponseStatusException.class, () ->
                auth.actualizarPerfil(token, new PerfilRequest("Nombre Nuevo", usuario + "@example.test", "mal", "ClaveNueva-123")));
        var actualizado = auth.actualizarPerfil(token, new PerfilRequest(
                "Nombre Nuevo", usuario + "@example.test", "", ""
        ));
        assertEquals("OPERADOR", actualizado.rol());
        assertEquals("Nombre Nuevo", actualizado.nombre());
    }

    @Test
    void elRolGerencialEsNecesarioParaCrudDeCatalogo() {
        String usuario = "rol-" + System.nanoTime();
        var registrado = auth.registrar(new RegistroRequest(
                "Usuario operador", usuario, usuario + "@example.test", "ClaveSegura-123"
        ));
        assertThrows(ResponseStatusException.class, () ->
                auth.requerirRoles("Bearer " + registrado.token(), "GERENCIAL"));
    }
}
