package client;
import config.YamlConfig;
import org.junit.jupiter.api.*;
import service.RebirthProgressService;
import java.lang.reflect.Field;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class RebirthPathTest {
    boolean oldEnabled;int oldReset;
    @BeforeEach void setup(){oldEnabled=YamlConfig.config.server.USE_REBIRTH_SYSTEM;oldReset=YamlConfig.config.server.REBIRTH_RESET_LEVEL;YamlConfig.config.server.USE_REBIRTH_SYSTEM=true;YamlConfig.config.server.REBIRTH_RESET_LEVEL=1;}
    @AfterEach void restore(){YamlConfig.config.server.USE_REBIRTH_SYSTEM=oldEnabled;YamlConfig.config.server.REBIRTH_RESET_LEVEL=oldReset;}
    void set(Character p,String name,Object value)throws Exception{Field f=Character.class.getDeclaredField(name);f.setAccessible(true);f.set(p,value);}
    Character player(Job job,int level)throws Exception {
        Character p=mock(Character.class,CALLS_REAL_METHODS);set(p,"job",job);set(p,"level",level);
        doAnswer(i->{set(p,"job",i.getArgument(0));return null;}).when(p).changeJob(any());
        doAnswer(i->{p.setLevel(p.getLevel()+1);return null;}).when(p).levelUp(true);
        return p;
    }
    @Test void allThreeStartingPathsShareOnePersistedResetFlow()throws Exception {
        RebirthProgressService service=mock(RebirthProgressService.class);
        try(var services=mockStatic(RebirthProgressService.class)) {
            services.when(RebirthProgressService::getInstance).thenReturn(service);
            for(Job target:new Job[]{Job.BEGINNER,Job.LEGEND,Job.NOBLESSE}) {
                Character p=player(Job.HERO,200);assertTrue(p.executeReborn(target));
                assertEquals(target,p.getJob());assertEquals(1,p.getLevel());verify(service,times(1)).incrementRebirthCount(p);
                assertFalse(p.executeReborn(target));verify(service,times(1)).incrementRebirthCount(p);
            }
        }
    }
    @Test void everyCygnusFinalJobNowRequiresTwoHundredLikeAranAndExplorers()throws Exception {
        try(var services=mockStatic(RebirthProgressService.class)) {
            RebirthProgressService service=mock(RebirthProgressService.class);services.when(RebirthProgressService::getInstance).thenReturn(service);
            for(Job current:new Job[]{Job.DAWNWARRIOR4,Job.BLAZEWIZARD4,Job.WINDARCHER4,Job.NIGHTWALKER4,Job.THUNDERBREAKER4}) {
                Character p=player(current,199);assertEquals(200,p.getRebirthRequiredLevel());assertFalse(p.executeReborn(Job.LEGEND));
                p.setLevel(200);assertTrue(p.executeReborn(Job.LEGEND));assertEquals(1,p.getLevel());
            }
            for(Job current:new Job[]{Job.HERO,Job.ARAN4}) {
                Character p=player(current,120);assertEquals(200,p.getRebirthRequiredLevel());assertFalse(p.executeReborn(Job.NOBLESSE));
                p.setLevel(200);assertTrue(p.executeReborn(Job.NOBLESSE));
            }
        }
    }
    @Test void persistenceFailureLeavesCurrentJobAndLevelUntouched()throws Exception {
        Character p=player(Job.HERO,200);RebirthProgressService service=mock(RebirthProgressService.class);
        doThrow(new IllegalStateException("Simulated save failure")).when(service).incrementRebirthCount(p);
        try(var services=mockStatic(RebirthProgressService.class)) {
            services.when(RebirthProgressService::getInstance).thenReturn(service);assertFalse(p.executeReborn(Job.LEGEND));
            assertEquals(Job.HERO,p.getJob());assertEquals(200,p.getLevel());verify(p,never()).changeJob(any());
        }
    }
    @Test void disabledSystemAndNonStarterJobCannotBypassRebirthRules()throws Exception {
        Character p=player(Job.HERO,200);
        try(var services=mockStatic(RebirthProgressService.class)) {
            assertFalse(p.executeReborn(Job.ARAN4));YamlConfig.config.server.USE_REBIRTH_SYSTEM=false;
            assertFalse(p.executeReborn(Job.LEGEND));services.verifyNoInteractions();assertEquals(200,p.getLevel());
        }
    }
    @Test void normalRebirthKeepsItsExplorerStartingPath()throws Exception {
        Character p=player(Job.ARAN4,200);
        try(var services=mockStatic(RebirthProgressService.class)) {
            services.when(RebirthProgressService::getInstance).thenReturn(mock(RebirthProgressService.class));
            assertTrue(p.executeReborn());assertEquals(Job.BEGINNER,p.getJob());
        }
    }
}
