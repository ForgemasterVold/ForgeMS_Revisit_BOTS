package net.server.guild;

import client.Character;
import config.YamlConfig;
import net.packet.Packet;
import net.server.Server;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import tools.DatabaseConnection;
import org.h2.jdbcx.JdbcDataSource;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.ReentrantLock;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForgeGuildServiceTest {
    private JdbcDataSource database() throws SQLException {
        var ds=new JdbcDataSource();ds.setURL("jdbc:h2:mem:guild"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        try(var c=ds.getConnection();var st=c.createStatement()) {
            st.execute("CREATE TABLE characters(id INT PRIMARY KEY, name VARCHAR(20) DEFAULT 'Tester', level INT DEFAULT 1, job INT DEFAULT 0, guildid INT DEFAULT 0, guildrank INT DEFAULT 5, allianceRank INT DEFAULT 5)");
            st.execute("CREATE TABLE guilds(guildid INT AUTO_INCREMENT PRIMARY KEY, leader INT, name VARCHAR(45), signature INT, GP INT DEFAULT 0, logo INT DEFAULT 0, logoColor INT DEFAULT 0, logoBG INT DEFAULT 0, logoBGColor INT DEFAULT 0, capacity INT DEFAULT 10, rank1title VARCHAR(45) DEFAULT 'Master', rank2title VARCHAR(45) DEFAULT 'Jr', rank3title VARCHAR(45) DEFAULT 'Member', rank4title VARCHAR(45) DEFAULT 'Member', rank5title VARCHAR(45) DEFAULT 'Member', notice VARCHAR(101) DEFAULT '', allianceId INT DEFAULT 0)");
            st.execute("INSERT INTO characters(id) VALUES(1),(2),(3)");
        }
        return ds;
    }
    private int number(JdbcDataSource ds,String sql)throws SQLException {
        try(var c=ds.getConnection();var st=c.createStatement();var rs=st.executeQuery(sql)){assertTrue(rs.next());return rs.getInt(1);}
    }
    @Test void minimalNamesAllowNumbersSpacesPunctuationAndSingleCharacter() {
        for(String value:List.of("A","Forge 83","O'Forge","[Guild]!?","123456789012"))assertEquals(value,ForgeGuildService.normalizeName(value));
        assertEquals("Forge",ForgeGuildService.normalizeName("  Forge  "));
        for(String value:Arrays.asList(null,"","   ","1234567890123","#rGuild","Hi\nThere","\u200bGuild"))assertNull(ForgeGuildService.normalizeName(value));
    }
    @Test void creationCommitsGeneratedIdAndLeaderRankTogetherAndRejectsDuplicates()throws Exception {
        var ds=database();
        try(var db=mockStatic(DatabaseConnection.class)) {
            db.when(DatabaseConnection::getConnection).thenAnswer(a->ds.getConnection());
            int id=Guild.createGuild(1,"O'Forge");assertTrue(id>0);
            assertEquals(id,number(ds,"SELECT guildid FROM characters WHERE id=1"));
            assertEquals(1,number(ds,"SELECT guildrank FROM characters WHERE id=1"));
            assertEquals(0,Guild.createGuild(2,"o'forge"));assertEquals(0,Guild.createGuild(1,"Another"));
            assertEquals(1,number(ds,"SELECT COUNT(*) FROM guilds"));assertEquals(0,number(ds,"SELECT guildid FROM characters WHERE id=2"));
        }
    }
    @Test void membershipFailureRollsBackTheGuildRow()throws Exception {
        var ds=database();try(var c=ds.getConnection();var st=c.createStatement()){st.execute("ALTER TABLE characters ADD CONSTRAINT refuse_membership CHECK(guildid=0)");}
        try(var db=mockStatic(DatabaseConnection.class)) {
            db.when(DatabaseConnection::getConnection).thenAnswer(a->ds.getConnection());
            assertEquals(0,Guild.createGuild(1,"Rollback"));assertEquals(0,number(ds,"SELECT COUNT(*) FROM guilds"));
        }
    }
    @Test void simultaneousSameNameCreationCannotCreateTwoGuilds()throws Exception {
        var ds=database();var executor=Executors.newFixedThreadPool(2);
        try {
            List<Callable<Integer>> jobs=new ArrayList<>();
            for(int id:List.of(1,2)) jobs.add(()->{
                try(var db=mockStatic(DatabaseConnection.class)) {db.when(DatabaseConnection::getConnection).thenAnswer(a->ds.getConnection());return Guild.createGuild(id,"OneName");}
            });
            var results=executor.invokeAll(jobs);assertEquals(1,results.stream().filter(f->{try{return f.get()>0;}catch(Exception e){throw new RuntimeException(e);}}).count());
            assertEquals(1,number(ds,"SELECT COUNT(*) FROM guilds"));
        } finally {executor.shutdownNow();}
    }
    private record PlayerFixture(Character player,AtomicInteger wallet,GuildCharacter member) {}
    private PlayerFixture player(int balance) {
        Character player=mock(Character.class);var wallet=new AtomicInteger(balance);var member=mock(GuildCharacter.class);
        when(player.getMGC()).thenReturn(member);when(player.getId()).thenReturn(1);
        when(player.trySpendMeso(anyInt())).thenAnswer(a->{int cost=a.getArgument(0);return wallet.get()>=cost && wallet.addAndGet(-cost)>=0;});
        doAnswer(a->{wallet.addAndGet(a.getArgument(0));return null;}).when(player).gainMeso(anyInt(),eq(true),eq(false),eq(true));
        return new PlayerFixture(player,wallet,member);
    }
    @Test void directCreationNeedsNoPartyMapOrLevelAndChargesOnceOnSuccess() {
        var f=player(100000);var server=mock(Server.class);var guild=mock(Guild.class);
        try(var servers=mockStatic(Server.class);var packets=mockStatic(GuildPackets.class)) {
            servers.when(Server::getInstance).thenReturn(server);when(server.createGuild(1,"Forge 83")).thenReturn(7);
            when(server.getGuild(7,0,f.player)).thenReturn(guild);packets.when(()->GuildPackets.showGuildInfo(f.player)).thenReturn(mock(Packet.class));
            assertTrue(ForgeGuildService.create(f.player,"Forge 83").contains("created"));
            assertEquals(100000-ForgeGuildService.creationFee(),f.wallet.get());
            verify(f.member).setGuildId(7);verify(f.member).setGuildRank(1);verify(f.member).setAllianceRank(5);
            verify(f.player,never()).getParty();verify(f.player,never()).getMapId();verify(f.player,never()).getLevel();
        }
    }
    @Test void failedCreationRefundsAndInsufficientFundsNeverTouchPersistence() {
        var server=mock(Server.class);var f=player(100000);
        try(var servers=mockStatic(Server.class)) {
            servers.when(Server::getInstance).thenReturn(server);
            assertTrue(ForgeGuildService.create(f.player,"Taken").contains("refunded"));assertEquals(100000,f.wallet.get());
            var poor=player(0);assertTrue(ForgeGuildService.create(poor.player,"Guild").contains("mesos"));verify(server,never()).createGuild(1,"Guild");
            assertNull(ForgeGuildService.normalizeName("#bad"));
        }
    }
    @Test void expansionRequiresLeaderChargesConfiguredFeeAndRefundsFailures() {
        var f=player(100000);var guild=mock(Guild.class);var server=mock(Server.class);
        when(f.player.getGuildId()).thenReturn(7);when(f.player.getGuildRank()).thenReturn(5);when(f.player.getGuild()).thenReturn(guild);when(guild.getCapacity()).thenReturn(10);
        assertTrue(ForgeGuildService.expand(f.player).contains("leader"));verify(f.player,never()).trySpendMeso(anyInt());
        when(f.player.getGuildRank()).thenReturn(1);
        try(var servers=mockStatic(Server.class)) {
            servers.when(Server::getInstance).thenReturn(server);
            assertTrue(ForgeGuildService.expand(f.player).contains("refunded"));assertEquals(100000,f.wallet.get());
            when(server.increaseGuildCapacity(7)).thenReturn(true);assertTrue(ForgeGuildService.expand(f.player).contains("slots"));
            assertEquals(100000-Guild.getIncreaseGuildCost(10),f.wallet.get());
            when(guild.getCapacity()).thenReturn(100);int current=f.wallet.get();assertTrue(ForgeGuildService.expand(f.player).contains("maximum"));assertEquals(current,f.wallet.get());
        }
    }
    @Test void capacityPersistsInFiveSlotStepsAndStopsAtOneHundred()throws Exception {
        var ds=database();var server=mock(Server.class);when(server.getOpenChannels(0)).thenReturn(Set.of());
        try(var db=mockStatic(DatabaseConnection.class);var servers=mockStatic(Server.class)) {
            db.when(DatabaseConnection::getConnection).thenAnswer(a->ds.getConnection());servers.when(Server::getInstance).thenReturn(server);
            int id=Guild.createGuild(1,"Capacity");Guild guild=new Guild(id,0);
            for(int capacity=15;capacity<=100;capacity+=5){assertTrue(guild.increaseCapacity());assertEquals(capacity,guild.getCapacity());assertEquals(capacity,number(ds,"SELECT capacity FROM guilds WHERE guildid="+id));}
            assertFalse(guild.increaseCapacity());
        }
    }
    @Test void realWalletReservationCannotOverspendWhenRequestsRace()throws Exception {
        Character player=mock(Character.class,org.mockito.Answers.CALLS_REAL_METHODS);
        var meso=Character.class.getDeclaredField("meso");meso.setAccessible(true);meso.set(player,new AtomicInteger(1000));
        var lock=Character.class.getDeclaredField("petLock");lock.setAccessible(true);lock.set(player,new ReentrantLock());
        doNothing().when(player).sendPacket(any(Packet.class));
        var executor=Executors.newFixedThreadPool(4);
        try {
            List<Callable<Boolean>> jobs=new ArrayList<>();for(int i=0;i<20;i++)jobs.add(()->player.trySpendMeso(100));
            int success=0;for(var result:executor.invokeAll(jobs))if(result.get())success++;
            assertEquals(10,success);assertEquals(0,player.getMeso());assertFalse(player.trySpendMeso(1));
        }finally{executor.shutdownNow();}
    }
}
