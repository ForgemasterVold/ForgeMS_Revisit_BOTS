package scripting;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgePartyQuestConfigurationTest {
    @ParameterizedTest
    @CsvSource({
            "HenesysPQ.js,1012112.js,6",
            "KerningPQ.js,9020000.js,4",
            "LudiPQ.js,2040034.js,6",
            "GuildQuest.js,9040000.js,30"
    })
    void supportsAnyLevelSoloAndPartyEntry(String eventName, String npcName, int maximumPlayers)
            throws Exception {
        String eventScript = Files.readString(Path.of("scripts", "event", eventName));
        String npcScript = Files.readString(Path.of("scripts", "npc", npcName));

        assertTrue(eventScript.contains("var minPlayers = 1, maxPlayers = " + maximumPlayers + ";"));
        assertTrue(eventScript.contains("var minLevel = 1, maxLevel = 255;"));
        assertTrue(npcScript.contains("cm.sendYesNo("));
        assertTrue(npcScript.contains("em.startInstance(cm.getPlayer())"));
        assertTrue(npcScript.contains("em.startInstance(cm.getParty(), cm.getPlayer().getMap(), 1)"));
        assertFalse(npcScript.contains("cm.isUsingOldPqNpcStyle()"));
    }
}
