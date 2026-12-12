package database.event;

import database.event.EventWinnerDao.EventRow;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventWinnerDaoTest {
    @Test
    void storesMultipleWinnersUnderOneEventInOrder() {
        Jdbi jdbi=Jdbi.create("jdbc:h2:mem:winners;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbi.useHandle(h->{h.execute("CREATE TABLE forge_events(id BIGINT AUTO_INCREMENT PRIMARY KEY,created_at TIMESTAMP(3) NOT NULL,hosting_gm_id INT NOT NULL,hosting_gm_name VARCHAR(32) NOT NULL,event_type VARCHAR(128) NOT NULL)");h.execute("CREATE TABLE forge_event_winners(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT NOT NULL,entry_order INT NOT NULL,winner_name VARCHAR(64) NOT NULL,reward_description VARCHAR(512) NOT NULL)");});
        EventWinnerDao dao=new EventWinnerDao(jdbi::open);dao.insert(new EventRow(0, Instant.parse("2026-08-23T01:00:00Z"),10,"Casey","Scavenger Hunt",List.of("A","B"),List.of("Leaf","NX")));
        EventRow row=dao.findRecent(10).getFirst();assertEquals(List.of("A","B"),row.winners());assertEquals(List.of("Leaf","NX"),row.rewards());
    }
}
