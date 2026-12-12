package database;

import liquibase.Liquibase;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NxRewardMigrationTest {
    @Test
    void createsPersistentClaimAndLevelRewardLedgers() throws Exception {
        String databaseName = "nx_migration_" + UUID.randomUUID().toString().replace('-', '_');
        try (Connection connection = DriverManager.getConnection(
                "jdbc:h2:mem:%s;MODE=MySQL;DB_CLOSE_DELAY=-1".formatted(databaseName))) {
            connection.createStatement().execute(
                    "CREATE TABLE accounts (id INT PRIMARY KEY, nxCredit INT)");
            connection.createStatement().execute(
                    "CREATE TABLE characters (id INT PRIMARY KEY, accountid INT NOT NULL)");

            Liquibase liquibase = new Liquibase(
                    "db/extensions/003-forgems-nx-rewards.xml",
                    new ClassLoaderResourceAccessor(),
                    new JdbcConnection(connection));
            liquibase.update();

            assertEquals(1, tableCount(connection, "FORGE_NX_CLAIMS"));
            assertEquals(1, tableCount(connection, "FORGE_NX_LEVEL_REWARDS"));
            assertEquals(3, primaryKeyColumnCount(connection, "FORGE_NX_LEVEL_REWARDS"));
        }
    }

    private static int tableCount(Connection connection, String tableName) throws Exception {
        try (ResultSet result = connection.getMetaData().getTables(null, null, tableName, new String[]{"TABLE"})) {
            int count = 0;
            while (result.next()) {
                count++;
            }
            return count;
        }
    }

    private static int primaryKeyColumnCount(Connection connection, String tableName) throws Exception {
        try (ResultSet result = connection.getMetaData().getPrimaryKeys(null, null, tableName)) {
            int count = 0;
            while (result.next()) {
                count++;
            }
            return count;
        }
    }
}
