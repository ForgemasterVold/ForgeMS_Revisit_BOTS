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

class RebirthMigrationTest {
    @Test
    void preservesExistingCountsAndDefaultWhileChangingToBigInt() throws Exception {
        String databaseName = "rebirth_migration_" + UUID.randomUUID().toString().replace('-', '_');
        try (Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:%s;MODE=MySQL;DB_CLOSE_DELAY=-1".formatted(databaseName))) {
            connection.createStatement().execute("""
                    CREATE TABLE characters (
                        id INT PRIMARY KEY,
                        reborns INT NOT NULL DEFAULT 0
                    )
                    """);
            connection.createStatement().execute("INSERT INTO characters (id, reborns) VALUES (1, 17)");

            Liquibase liquibase = new Liquibase(
                    "db/extensions/002-reborns-bigint.xml",
                    new ClassLoaderResourceAccessor(),
                    new JdbcConnection(connection));
            liquibase.update();

            try (ResultSet result = connection.createStatement().executeQuery(
                    "SELECT reborns FROM characters WHERE id = 1")) {
                result.next();
                assertEquals(17L, result.getLong(1));
                assertEquals(Types.BIGINT, result.getMetaData().getColumnType(1));
            }

            connection.createStatement().execute("INSERT INTO characters (id) VALUES (2)");
            try (ResultSet result = connection.createStatement().executeQuery(
                    "SELECT reborns FROM characters WHERE id = 2")) {
                result.next();
                assertEquals(0L, result.getLong(1));
            }
        }
    }
}
