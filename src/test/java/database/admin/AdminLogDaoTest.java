package database.admin;

import database.admin.AdminLogDao.AdminLogRow;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminLogDaoTest {
    @Test
    void persistsAndLoadsNullableTargetAuditRows() {
        Jdbi jdbi=Jdbi.create("jdbc:h2:mem:admin_log;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbi.useHandle(h->h.execute("CREATE TABLE forge_admin_log("
                + "id BIGINT AUTO_INCREMENT PRIMARY KEY,created_at TIMESTAMP(3) NOT NULL,"
                + "actor_character_id INT NOT NULL,actor_name VARCHAR(32) NOT NULL,"
                + "actor_gm_level INT NOT NULL,action_type VARCHAR(96) NOT NULL,"
                + "target_character_id INT NULL,target_name VARCHAR(32) NULL,details CLOB NOT NULL)"));
        AdminLogDao dao=new AdminLogDao(jdbi::open);dao.insert(new AdminLogRow(0, Instant.parse("2026-08-23T01:00:00Z"),10,"Casey",6,"CONSOLE_TEST",0,"","safe=true"));
        AdminLogRow loaded=dao.findRecent(1).getFirst();assertEquals("Casey",loaded.actorName());assertEquals(0,loaded.targetId());assertEquals("safe=true",loaded.details());
    }
}
