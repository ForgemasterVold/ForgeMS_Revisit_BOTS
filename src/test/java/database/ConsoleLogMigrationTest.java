package database;

import liquibase.Liquibase;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConsoleLogMigrationTest {
    @Test
    void createsAdminWinnerAndExchangeLedgers() throws Exception {
        try(Connection connection=DriverManager.getConnection("jdbc:h2:mem:console_logs;MODE=MySQL;DB_CLOSE_DELAY=-1")){
            Liquibase liquibase=new Liquibase("db/extensions/004-forgems-console-logs.xml",new ClassLoaderResourceAccessor(),new JdbcConnection(connection));liquibase.update();
            for(String table: new String[]{"FORGE_ADMIN_LOG","FORGE_EVENTS","FORGE_EVENT_WINNERS","FORGE_EXCHANGE_LOG","FORGE_EXCHANGE_ITEMS"})assertEquals(1,tableCount(connection,table));
        }
    }
    private static int tableCount(Connection connection,String table)throws Exception{try(ResultSet rows=connection.getMetaData().getTables(null,null,table,new String[]{"TABLE"})){int count=0;while(rows.next())count++;return count;}}
}
