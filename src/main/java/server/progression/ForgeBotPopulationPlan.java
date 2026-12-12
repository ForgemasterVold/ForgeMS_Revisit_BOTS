package server.progression;

import java.util.ArrayList;
import java.util.List;

/** Bounded session population, shared by startup and GM recovery commands. */
public final class ForgeBotPopulationPlan {
    public enum Role { SOCIAL, TRAINING }
    public record Slot(String name, int mapId, int minLevel, int maxLevel, Role role) {}
    private ForgeBotPopulationPlan() {}

    public static List<Slot> slots() {
        List<Slot> result = new ArrayList<>();
        // FM first so an administrator can verify it without waiting for all towns.
        result.add(new Slot("fm-social-1", 910000000, 30, 60, Role.SOCIAL));
        result.add(new Slot("fm-social-2", 910000000, 70, 100, Role.SOCIAL));
        int[][] bands = {{10,25},{30,60},{60,90},{90,120},{120,160},{160,190}};
        for (int i = 0; i < bands.length; i++) {
            result.add(new Slot("fm-training-" + (i + 1), 910000001 + i,
                    bands[i][0], bands[i][1], Role.TRAINING));
        }
        int[][] hubs = {
            {104000000,1,15},{100000000,10,30},{101000000,15,40},{102000000,20,50},
            {103000000,15,40},{105040300,30,70},{120000000,15,40},{200000000,35,65},
            {211000000,50,85},{220000000,35,65},{221000000,40,65},{222000000,45,75},
            {230000000,60,100},{240000000,85,140},{250000000,45,85},{251000000,55,90},
            {260000000,25,55},{261000000,50,90},{800000000,60,100},{801000000,70,120},
            {540000000,60,110},{600000000,40,100}
        };
        for (int[] hub : hubs) {
            result.add(new Slot("town-" + hub[0], hub[0], hub[1], hub[2], Role.SOCIAL));
            for (int i = 1; i <= 2; i++) result.add(new Slot("field-" + hub[0] + "-" + i,
                    hub[0], hub[1], hub[2], Role.TRAINING));
        }
        return List.copyOf(result);
    }
}
