package server.life;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForgeFmDropPolicyTest {
    @Test void allFmMapsAllowOnlyMesosAndPotions() {
        for (int map = 910000000; map <= 910000022; map++) {
            for (int allowed : new int[]{0, 2000000, 2000002, 2000004, 2000005, 2000006})
                assertTrue(ForgeFmDropPolicy.allows(map, allowed));
            for (int blocked : new int[]{1302000, 2040002, 2340000, 2280000, 2290000,
                    4000001, 4000313, 4001126, 4031019, 4031865, 3010000, 2020000, 2001000})
                assertFalse(ForgeFmDropPolicy.allows(map, blocked), "FM " + map + " item " + blocked);
        }
    }
    @Test void otherMapsKeepTheirExistingDropEligibility() {
        for (int map : new int[]{100000000, 104040000, 240060100, 910000023, 922000000})
            for (int item : new int[]{0, 2000000, 1302000, 2040002, 4000313, 4031019})
                assertTrue(ForgeFmDropPolicy.allows(map, item));
    }
}
