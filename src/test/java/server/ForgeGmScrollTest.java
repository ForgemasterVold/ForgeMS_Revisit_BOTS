package server;
import client.Character;
import client.inventory.Equip;
import config.YamlConfig;
import org.junit.jupiter.api.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class ForgeGmScrollTest {
    @BeforeAll static void initializeReadOnlyCatalogWithoutAProductionDatabase() throws Exception {
        try(var database=mockStatic(tools.DatabaseConnection.class)) {
            java.sql.Connection connection=mock(java.sql.Connection.class);
            java.sql.PreparedStatement statement=mock(java.sql.PreparedStatement.class);
            java.sql.ResultSet rows=mock(java.sql.ResultSet.class);
            when(connection.prepareStatement(anyString())).thenReturn(statement);when(statement.executeQuery()).thenReturn(rows);
            database.when(tools.DatabaseConnection::getConnection).thenReturn(connection);
            ItemInformationProvider.getInstance();
        }
    }
    boolean oldPerfect,oldAll,oldSlots;
    @BeforeEach void setup(){oldPerfect=YamlConfig.config.server.USE_PERFECT_GM_SCROLL;oldAll=YamlConfig.config.server.USE_100_PERCENT_SCROLL_SUCCESS;oldSlots=YamlConfig.config.server.USE_PERFECT_SCROLLING;YamlConfig.config.server.USE_PERFECT_GM_SCROLL=false;YamlConfig.config.server.USE_100_PERCENT_SCROLL_SUCCESS=false;YamlConfig.config.server.USE_PERFECT_SCROLLING=false;}
    @AfterEach void restore(){YamlConfig.config.server.USE_PERFECT_GM_SCROLL=oldPerfect;YamlConfig.config.server.USE_100_PERCENT_SCROLL_SUCCESS=oldAll;YamlConfig.config.server.USE_PERFECT_SCROLLING=oldSlots;}
    ItemInformationProvider provider(int success) {
        ItemInformationProvider ii=mock(ItemInformationProvider.class,CALLS_REAL_METHODS);
        doReturn(Map.of("success",success,"cursed",100,"STR",5,"PAD",3)).when(ii).getEquipStats(2043001);
        doReturn(List.of()).when(ii).getScrollReqs(anyInt());doReturn(0).when(ii).getEquipLevel(anyInt(),anyBoolean());doReturn(false).when(ii).isCash(anyInt());doReturn("Test item").when(ii).getName(anyInt());return ii;
    }
    @Test void nineThousandNineHundredNinetyNinePerfectApplicationsKeepSlotsAndNeverWrapStats() {
        ItemInformationProvider ii=provider(0);
        try(var providers=mockStatic(ItemInformationProvider.class,CALLS_REAL_METHODS)) {
            providers.when(ItemInformationProvider::getInstance).thenReturn(ii);Equip e=new Equip(1302000,(short)1,0);e.setStr((short)32760);e.setWatk((short)10);e.setLevel((byte)127);
            Equip result=ForgeGmScrollService.calculate(ii,e,2043001,9872);
            assertEquals(0,result.getUpgradeSlots());assertEquals(32767,result.getStr());assertEquals(29626,result.getWatk());assertEquals(9999,result.getLevel());
            assertEquals(32760,e.getStr());assertEquals(10,e.getWatk());assertEquals(127,e.getLevel());
        }
    }
    @Test void ordinaryGmScrollingPreservesSlotsEvenWithPerfectGmSettingDisabled() {
        ItemInformationProvider ii=provider(100);
        try(var providers=mockStatic(ItemInformationProvider.class,CALLS_REAL_METHODS)) {
            providers.when(ItemInformationProvider::getInstance).thenReturn(ii);Equip e=new Equip(1302000,(short)1,7);
            assertSame(e,ii.scrollEquipWithId(e,2043001,false,0,true));assertEquals(7,e.getUpgradeSlots());assertEquals(5,e.getStr());
            e.setUpgradeSlots((byte)0);ii.scrollEquipWithId(e,2043001,false,0,true);assertEquals(0,e.getUpgradeSlots());assertEquals(10,e.getStr());
        }
    }
    @Test void ordinaryPlayersStillConsumeUpgradeSlots() {
        ItemInformationProvider ii=provider(100);
        try(var providers=mockStatic(ItemInformationProvider.class,CALLS_REAL_METHODS)) {
            providers.when(ItemInformationProvider::getInstance).thenReturn(ii);Equip e=new Equip(1302000,(short)1,7);ii.scrollEquipWithId(e,2043001,false,0,false);assertEquals(6,e.getUpgradeSlots());
        }
    }
    @Test void ordinaryFailedCursedScrollUsesASlotButCannotDestroyTheEquipment() {
        ItemInformationProvider ii=provider(0);
        try(var providers=mockStatic(ItemInformationProvider.class,CALLS_REAL_METHODS)) {
            providers.when(ItemInformationProvider::getInstance).thenReturn(ii);Equip e=new Equip(1302000,(short)1,7);
            assertSame(e,ii.scrollEquipWithId(e,2043001,false,0,false));assertEquals(6,e.getUpgradeSlots());assertEquals(0,e.getStr());
        }
    }
    @Test void evenZeroPercentCursedScrollsAlwaysSucceedOnGmAccounts() {
        ItemInformationProvider ii=provider(0);
        try(var providers=mockStatic(ItemInformationProvider.class,CALLS_REAL_METHODS)) {
            providers.when(ItemInformationProvider::getInstance).thenReturn(ii);Equip e=new Equip(1302000,(short)1,0);
            assertSame(e,ii.scrollEquipWithId(e,2043001,false,0,true));assertEquals(0,e.getUpgradeSlots());assertEquals(5,e.getStr());
        }
    }
    @Test void cannotRequestPerfectRewardModeWithoutGmAuthority() {
        ItemInformationProvider ii=provider(100);assertThrows(IllegalArgumentException.class,()->ii.scrollEquipWithId(null,2043001,false,0,false,true));
        Character p=mock(Character.class);when(p.gmLevel()).thenReturn(2);assertThrows(IllegalArgumentException.class,()->ForgeGmScrollService.requireGm(p));
    }
    @Test void committedRewardUpdatesTheSameWornItemAndPersistsWithoutChangingOwnershipOrSlots() {
        ItemInformationProvider ii=provider(0);
        try(var providers=mockStatic(ItemInformationProvider.class,CALLS_REAL_METHODS);var audits=mockStatic(server.console.ConsoleAuditService.class);var packets=mockStatic(tools.PacketCreator.class)) {
            providers.when(ItemInformationProvider::getInstance).thenReturn(ii);
            var audit=mock(server.console.ConsoleAuditService.class);audits.when(server.console.ConsoleAuditService::getInstance).thenReturn(audit);
            Character gm=mock(Character.class),target=mock(Character.class);client.Client gc=mock(client.Client.class),tc=mock(client.Client.class);
            when(gm.gmLevel()).thenReturn(3);when(gm.isLoggedinWorld()).thenReturn(true);when(target.isLoggedinWorld()).thenReturn(true);when(gm.getId()).thenReturn(1);when(target.getId()).thenReturn(2);when(target.getName()).thenReturn("Winner");
            when(gm.getClient()).thenReturn(gc);when(target.getClient()).thenReturn(tc);when(gc.tryacquireClient()).thenReturn(true);when(tc.tryacquireClient()).thenReturn(true);
            var inventory=new client.inventory.Inventory(target,client.inventory.InventoryType.EQUIPPED,(byte)96);
            Equip item=new Equip(1302000,(short)-11,0);item.setStr((short)10);item.setOwner("Winner MSI");inventory.addItemFromDB(item);when(target.getInventory(client.inventory.InventoryType.EQUIPPED)).thenReturn(inventory);
            var choice=new ForgeGmScrollService.EquipmentChoice(target,client.inventory.InventoryType.EQUIPPED,(short)-11,item,"Sword");
            assertTrue(ForgeGmScrollService.apply(gm,choice,2043001,3).contains("Applied 3"));
            assertSame(item,inventory.getItem((short)-11));assertEquals(25,item.getStr());assertEquals(0,item.getUpgradeSlots());assertEquals("Winner MSI",item.getOwner());
            verify(target).saveCharToDB();verify(target).equipChanged();verify(gc).releaseClient();verify(tc).releaseClient();verify(audit).record(eq(gm),eq("GM_REWARD_SCROLL"),eq(target),contains("applications=3"));
        }
    }
    @Test void replacedEquipmentCannotBeAccidentallyScrolledAfterMenuSelection() {
        ItemInformationProvider ii=provider(0);
        try(var providers=mockStatic(ItemInformationProvider.class,CALLS_REAL_METHODS)) {
            providers.when(ItemInformationProvider::getInstance).thenReturn(ii);Character gm=mock(Character.class),target=mock(Character.class);client.Client gc=mock(client.Client.class),tc=mock(client.Client.class);
            when(gm.gmLevel()).thenReturn(3);when(gm.isLoggedinWorld()).thenReturn(true);when(target.isLoggedinWorld()).thenReturn(true);when(gm.getId()).thenReturn(1);when(target.getId()).thenReturn(2);when(gm.getClient()).thenReturn(gc);when(target.getClient()).thenReturn(tc);when(gc.tryacquireClient()).thenReturn(true);when(tc.tryacquireClient()).thenReturn(true);
            var inventory=new client.inventory.Inventory(target,client.inventory.InventoryType.EQUIP,(byte)96);Equip original=new Equip(1302000,(short)1,7),replacement=new Equip(1302000,(short)1,7);inventory.addItemFromDB(replacement);when(target.getInventory(client.inventory.InventoryType.EQUIP)).thenReturn(inventory);
            var choice=new ForgeGmScrollService.EquipmentChoice(target,client.inventory.InventoryType.EQUIP,(short)1,original,"Sword");
            assertTrue(ForgeGmScrollService.apply(gm,choice,2043001,3).contains("moved or was replaced"));assertEquals(0,replacement.getStr());verify(target,never()).saveCharToDB();
        }
    }
    @Test void badQuantitiesAndNonStatScrollsLeaveTheOriginalUntouched() {
        ItemInformationProvider ii=provider(100);
        try(var providers=mockStatic(ItemInformationProvider.class,CALLS_REAL_METHODS)) {
            providers.when(ItemInformationProvider::getInstance).thenReturn(ii);Equip e=new Equip(1302000,(short)1,7);
            for(int quantity:new int[]{-1,0,10000,Integer.MAX_VALUE})assertThrows(IllegalArgumentException.class,()->ForgeGmScrollService.calculate(ii,e,2043001,quantity));
            assertThrows(IllegalArgumentException.class,()->ForgeGmScrollService.calculate(ii,e,2049000,1));assertEquals(7,e.getUpgradeSlots());assertEquals(0,e.getStr());
        }
    }

    @Test void rewardScrollsApplyToOtherEquipmentCategoriesAndRejectCumulativeOverflow() {
        ItemInformationProvider ii=provider(0);
        try(var providers=mockStatic(ItemInformationProvider.class,CALLS_REAL_METHODS)) {
            providers.when(ItemInformationProvider::getInstance).thenReturn(ii);
            Equip hat=new Equip(1002000,(short)1,0);hat.setLevel(255);
            Equip result=ForgeGmScrollService.calculate(ii,hat,2043001,9744);
            assertEquals(9999,result.getLevel());assertEquals(0,result.getUpgradeSlots());assertEquals(255,hat.getLevel());
            assertThrows(IllegalArgumentException.class,()->ForgeGmScrollService.calculate(ii,result,2043001,1));
            assertEquals(9999,result.getLevel());
        }
    }
}
