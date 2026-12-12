package server.progression;

import client.Character;
import org.junit.jupiter.api.Test;
import soloMapling.ArtificialPlayer.BotPartySystem.BotRecruitManager;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForgeBotPartyPolicyTest {
    @Test void zeroChanceAskStillAcceptsAndArmsInviter() {
        Character bot = mock(Character.class), player = mock(Character.class);
        when(bot.getId()).thenReturn(21001);
        when(player.getId()).thenReturn(42);
        assertEquals(BotRecruitManager.RecruitAnswer.ACCEPTED,
                BotRecruitManager.rollPartyAsk(bot, player, 0, true));
        assertEquals(42, BotRecruitManager.armedInviterId(21001));
        BotRecruitManager.clearArmed(21001);
    }
}
