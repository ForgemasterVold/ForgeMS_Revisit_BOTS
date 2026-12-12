package database.exchange;

import database.exchange.ExchangeLogDao.ExchangeItemRow;
import database.exchange.ExchangeLogDao.ExchangeRow;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExchangeLogDaoTest {
    @Test
    void persistsCompletedTradeHeaderAndEveryItemDirection() {
        Jdbi jdbi=Jdbi.create("jdbc:h2:mem:exchange_log;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbi.useHandle(h->{h.execute("CREATE TABLE forge_exchange_log(id BIGINT AUTO_INCREMENT PRIMARY KEY,created_at TIMESTAMP(3) NOT NULL,exchange_type VARCHAR(32) NOT NULL,actor_a_id INT NOT NULL,actor_a_name VARCHAR(32) NOT NULL,actor_b_id INT NULL,actor_b_name VARCHAR(32) NULL,actor_a_mesos BIGINT NOT NULL,actor_b_mesos BIGINT NOT NULL,summary CLOB NOT NULL)");h.execute("CREATE TABLE forge_exchange_items(id BIGINT AUTO_INCREMENT PRIMARY KEY,exchange_id BIGINT NOT NULL,direction VARCHAR(32) NOT NULL,item_id INT NOT NULL,item_name VARCHAR(128) NOT NULL,quantity INT NOT NULL,item_details VARCHAR(1024) NOT NULL)");});
        ExchangeLogDao dao=new ExchangeLogDao(jdbi::open);dao.insert(new ExchangeRow(0, Instant.parse("2026-08-23T01:00:00Z"),"PLAYER_TRADE",10,"A",20,"B",100,200,"Completed",List.of(new ExchangeItemRow("A_TO_B",4000000,"Blue Snail Shell",3,"slot=1"),new ExchangeItemRow("B_TO_A",2040000,"Scroll",1,"slot=2"))));
        ExchangeRow row=dao.findRecent(10).getFirst();assertEquals("PLAYER_TRADE",row.type());assertEquals(2,row.items().size());assertEquals("B_TO_A",row.items().get(1).direction());
    }
}
