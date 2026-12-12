package server.maps.fmboss;
import org.junit.jupiter.api.Test;
import server.maps.MapleMap;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ExpandedBossCatalogTest {
    @Test void allBossesAreDistinctAndTheFourForbiddenEncounterFamiliesStayExcluded() {
        var bosses=ForgeFmBossDefinition.menuOrder();assertEquals(199,bosses.size());Set<Integer> ids=new HashSet<>();Set<String> names=new HashSet<>();
        for(var boss:bosses){assertTrue(ids.add(boss.mobId()));assertTrue(names.add(boss.displayName().toLowerCase(Locale.ROOT)));assertFalse(boss.displayName().toLowerCase(Locale.ROOT).matches(".*(zakum|papulatus|horntail|pink bean).*"));}
        for(String required:List.of("Manon","Griffey","Leviathan","Dodo","Lyka","Lilynouch","Bodyguard A","The Boss","Furious Targa","Furious Scarlion Boss","Capt. Latanica","King Slime","Papa Pixie","Alishar"))assertTrue(names.contains(required.toLowerCase(Locale.ROOT)),required);
    }
    @Test void pagedMenuIsBoundedAndListsEveryBossExactlyOnce() {
        MapleMap map=mock(MapleMap.class);when(map.getAllMonsters()).thenReturn(List.of());Set<Integer> found=new HashSet<>();
        for(int page=0;page<ForgeFmBossSpawnerService.menuPageCount();page++) {
            String text=ForgeFmBossSpawnerService.menuPageText(map,page);int count=0;
            var match=java.util.regex.Pattern.compile("#L(\\d+)#").matcher(text);
            while(match.find()){int id=Integer.parseInt(match.group(1));if(id>=10000)continue;assertTrue(found.add(id));count++;}
            assertTrue(count<=20);assertTrue(text.length()<3000);
        }
        assertEquals(199,found.size());
    }
}
