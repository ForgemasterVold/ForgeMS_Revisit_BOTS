package database.report;

import model.PlayerReportEntry;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportDaoTest {
    private Jdbi jdbi;
    private ReportDao reportDao;

    @BeforeEach
    void setUp() {
        String databaseName = "reports_" + UUID.randomUUID().toString().replace('-', '_');
        jdbi = Jdbi.create("jdbc:h2:mem:%s;MODE=MySQL;DB_CLOSE_DELAY=-1".formatted(databaseName));
        try (Handle handle = jdbi.open()) {
            handle.execute("CREATE TABLE characters (id INT PRIMARY KEY, name VARCHAR(13))");
            handle.execute("""
                    CREATE TABLE reports (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        reporttime TIMESTAMP NOT NULL,
                        reporterid INT NOT NULL,
                        victimid INT NOT NULL,
                        reason TINYINT NOT NULL,
                        chatlog TEXT NOT NULL,
                        description TEXT NOT NULL
                    )
                    """);
            handle.execute("INSERT INTO characters (id, name) VALUES (1, 'Reporter'), (2, 'Target')");
            handle.execute("""
                    INSERT INTO reports (reporttime, reporterid, victimid, reason, chatlog, description)
                    VALUES ('2026-08-21 10:00:00', 1, 2, 3, '', 'First'),
                           ('2026-08-21 11:00:00', 1, 999, 1, '', 'Newest')
                    """);
        }
        reportDao = new ReportDao(jdbi::open);
    }

    @Test
    void returnsNewestReportsWithCharacterNamesAndDeletedCharacterFallback() {
        List<PlayerReportEntry> reports = reportDao.findRecent(10);

        assertEquals(List.of("Newest", "First"), reports.stream().map(PlayerReportEntry::description).toList());
        assertEquals("#999", reports.getFirst().targetName());
        assertEquals("Reporter", reports.getFirst().reporterName());
    }

    @Test
    void validatesLimit() {
        assertThrows(IllegalArgumentException.class, () -> reportDao.findRecent(0));
        assertThrows(IllegalArgumentException.class, () -> reportDao.findRecent(101));
    }

    @Test
    void findsExactReportAndLatestReportForTargetName() {
        assertEquals("First", reportDao.findById(1).orElseThrow().description());
        assertEquals("First", reportDao.findLatestForTargetName("target").orElseThrow().description());
        assertTrue(reportDao.findById(999).isEmpty());
        assertTrue(reportDao.findLatestForTargetName("missing").isEmpty());
    }
}
