package server.maps.fm;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Static safety checks for the generated, reviewable ForgeMS shop migration. */
class ForgeShopExpansionSqlTest {
    private static final Path SQL = Path.of("src/main/resources/db/data/154-forgems-shop-expansion.sql");
    private static final Pattern ITEM_ROW = Pattern.compile(
            "(?m)^\\s*\\((\\d+),\\s*(\\d+),\\s*(\\d+),\\s*0,\\s*(\\d+)\\)[,;]\\s*$");
    private static final Set<Integer> REQUIRED_SHOPS = Set.of(
            9201300, 9201400, 9901001, 9901002, 9901003,
            9901004, 9901005, 9901006, 9901007, 9901008);

    @Test
    void generatedMigrationHasScopedTransactionalStructure() throws Exception {
        String sql = Files.readString(SQL);
        assertTrue(sql.contains("START TRANSACTION;"));
        assertTrue(sql.contains("SET SQL_SAFE_UPDATES = 0;"));
        assertTrue(sql.contains("DELETE FROM shopitems WHERE shopid IN (9201400, 9201300"));
        assertTrue(sql.contains("ON DUPLICATE KEY UPDATE npcid = VALUES(npcid);"));
        assertTrue(sql.endsWith("COMMIT;"));
        assertTrue(Files.exists(Path.of("tools/generate-forgems-shops.ps1")));
    }

    @Test
    void generatedRowsArePositiveUniqueAndComplete() throws Exception {
        String sql = Files.readString(SQL);
        Map<Integer, Set<Integer>> itemsByShop = new HashMap<>();
        Map<Integer, Set<Integer>> positionsByShop = new HashMap<>();
        Matcher matcher = ITEM_ROW.matcher(sql);
        int rowCount = 0;
        while (matcher.find()) {
            int shopId = Integer.parseInt(matcher.group(1));
            int itemId = Integer.parseInt(matcher.group(2));
            int price = Integer.parseInt(matcher.group(3));
            int position = Integer.parseInt(matcher.group(4));
            assertTrue(REQUIRED_SHOPS.contains(shopId));
            assertTrue(itemId > 0);
            assertTrue(price > 0);
            assertTrue(itemsByShop.computeIfAbsent(shopId, ignored -> new HashSet<>()).add(itemId),
                    "duplicate item " + itemId + " in shop " + shopId);
            assertTrue(positionsByShop.computeIfAbsent(shopId, ignored -> new HashSet<>()).add(position),
                    "duplicate position " + position + " in shop " + shopId);
            rowCount++;
        }
        assertTrue(rowCount > 4000, "the generated catalog should contain the current WZ inventory");
        for (int shopId : REQUIRED_SHOPS) {
            assertTrue(itemsByShop.containsKey(shopId), "missing shop rows for " + shopId);
        }

        Set<Integer> accessories = itemsByShop.get(9901008);
        assertFalse(accessories.stream().anyMatch(id -> id >= 1130000 && id < 1140000), "belts leaked into accessories");
        assertFalse(accessories.stream().anyMatch(id -> id >= 1140000 && id < 1143000), "medals leaked into accessories");
        for (int classShop : new int[]{9901001, 9901002, 9901003, 9901004, 9901005, 9901006}) {
            assertFalse(itemsByShop.get(classShop).stream().anyMatch(id -> id >= 1300000 && id < 1500000),
                    "weapon leaked into class armor shop " + classShop);
        }
        assertTrue(itemsByShop.get(9901007).stream().anyMatch(id -> id >= 1300000 && id < 1500000));
        assertTrue(itemsByShop.get(9201400).containsAll(Set.of(2049100, 2049101, 2049102, 2049103)));
        assertTrue(itemsByShop.get(9201400).contains(2340000));
        assertEquals(219, itemsByShop.get(9201400).size());
    }

    @Test
    void fredrickRoutesOnlyToGeneratedShopIds() throws Exception {
        String script = Files.readString(Path.of("scripts/npc/9030000.js"));
        assertTrue(script.contains("#eChoose your forge.#n"));
        for (int shopId : REQUIRED_SHOPS) {
            assertTrue(script.contains(String.valueOf(shopId)), "Fredrick is missing shop " + shopId);
        }
        assertTrue(script.contains("cm.openShopNPC(forgeShopIds[shopIndex]);"));
    }
}
