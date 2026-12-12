package database;

import liquibase.Liquibase;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Types;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GoldLeafMigrationTest {

    @Test
    void initializesExistingCharactersToZeroWithBigIntColumn() throws Exception {
        String databaseName = "migration_" + UUID.randomUUID().toString().replace('-', '_');
        try (Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:%s;MODE=MySQL;DB_CLOSE_DELAY=-1".formatted(databaseName))) {
            connection.createStatement().execute("CREATE TABLE characters (id INT PRIMARY KEY)");
            connection.createStatement().execute("INSERT INTO characters (id) VALUES (1)");

            Liquibase liquibase = new Liquibase(
                    "db/extensions/001-lifetime-gold-leaves-earned.xml",
                    new ClassLoaderResourceAccessor(),
                    new JdbcConnection(connection));
            liquibase.update();

            try (ResultSet result = connection.createStatement().executeQuery("""
                    SELECT lifetimeGoldLeavesEarned
                    FROM characters
                    WHERE id = 1
                    """)) {
                result.next();
                assertEquals(0L, result.getLong(1));
                assertEquals(Types.BIGINT, result.getMetaData().getColumnType(1));
            }
        }
    }
}
