package cl.stockscan.reportes;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class ReporteRepositoryTest {
    @Autowired ReporteRepository repo;
    @Test void guardaYRecuperaReporte() {
        var r = repo.save(new Reporte("2026-12-05T00:00:00Z", 288, 3, 3));
        assertNotNull(r.getId());
        assertEquals(288, repo.findAllByOrderByIdDesc().get(0).getUnidades());
    }
}
