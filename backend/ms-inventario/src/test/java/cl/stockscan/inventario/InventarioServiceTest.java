package cl.stockscan.inventario;

import cl.stockscan.inventario.InventarioDto.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:inventario_test", "spring.jpa.hibernate.ddl-auto=create-drop"})
class InventarioServiceTest {
    @Autowired InventarioService servicio;
    @Test void crudYConflicto() {
        var original = servicio.obtener();
        var p = new Producto("P-100", "12345678", "Producto test", "Test", "", 0);
        var creado = servicio.crear(new CambioProducto(original.version(), p));
        assertTrue(creado.datos().productos().contains(p));
        assertThrows(ResponseStatusException.class, () -> servicio.guardar(original));
        var cambiado = new Producto("P-100", "12345678", "Editado", "Test", "", 1);
        var editado = servicio.editar("P-100", new CambioProducto(creado.version(), cambiado));
        assertTrue(editado.datos().productos().contains(cambiado));
        assertThrows(ResponseStatusException.class, () -> servicio.eliminar("P-001", editado.version()));
        var eliminado = servicio.eliminar("P-100", editado.version());
        assertEquals(original.datos().productos(), eliminado.datos().productos());
    }
}
