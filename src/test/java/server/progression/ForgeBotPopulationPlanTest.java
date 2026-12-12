package server.progression;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForgeBotPopulationPlanTest {
    @Test void populationIsBoundedAndSlotNamesAreUnique() {
        var slots = ForgeBotPopulationPlan.slots();
        assertEquals(74, slots.size());
        assertEquals(slots.size(), slots.stream().map(ForgeBotPopulationPlan.Slot::name).distinct().count());
        assertThrows(UnsupportedOperationException.class, () -> slots.clear());
    }
    @Test void restoresTownFieldPopulationAndAddsSmallFmPresence() {
        var slots = ForgeBotPopulationPlan.slots();
        assertEquals(2, slots.stream().filter(s -> s.mapId() == 910000000).count());
        for (int room = 910000001; room <= 910000006; room++) {
            int selected = room;
            var matches = slots.stream().filter(s -> s.mapId() == selected).toList();
            assertEquals(1, matches.size());
            assertEquals(ForgeBotPopulationPlan.Role.TRAINING, matches.getFirst().role());
        }
        assertEquals(66, slots.stream().filter(s -> s.mapId() < 910000000).count());
    }
    @Test void noBossSpawnerRoomsAndAllLevelRangesValid() {
        for (var slot : ForgeBotPopulationPlan.slots()) {
            assertFalse(slot.mapId() >= 910000007 && slot.mapId() <= 910000022);
            assertTrue(slot.minLevel() >= 1 && slot.maxLevel() <= 200);
            assertTrue(slot.minLevel() <= slot.maxLevel());
        }
    }
}
