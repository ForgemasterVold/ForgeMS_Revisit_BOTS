package server.maps.fmboss;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.Point;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgeFmBossWzIntegrationTest {
    private static final Path WZ_ROOT = resolveWzRoot();

    @Test
    void selectedBossIdsMatchTheLiveV83LevelsHpAndCombatStats() throws Exception {
        Map<ForgeFmBossDefinition, ExpectedStats> expected = new LinkedHashMap<>();
        expected.put(ForgeFmBossDefinition.HEADLESS_HORSEMAN,
                new ExpectedStats("Headless Horseman", 101, 3_500_000, 600, -15));
        expected.put(ForgeFmBossDefinition.PIANUS,
                new ExpectedStats("Pianus", 110, 30_000_000, 790, 0));
        expected.put(ForgeFmBossDefinition.BIGFOOT,
                new ExpectedStats("Bigfoot", 110, 32_000_000, 1200, 90));
        expected.put(ForgeFmBossDefinition.BLACK_CROW,
                new ExpectedStats("Black Crow", 115, 35_000_000, 1000, 60));
        expected.put(ForgeFmBossDefinition.ANEGO,
                new ExpectedStats("Female Boss", 130, 75_000_000, 1200, 60));

        Element mobStrings = parse(WZ_ROOT.resolve(Path.of("String.wz", "Mob.img.xml")));
        for (Map.Entry<ForgeFmBossDefinition, ExpectedStats> entry : expected.entrySet()) {
            ForgeFmBossDefinition boss = entry.getKey();
            ExpectedStats stats = entry.getValue();

            Element stringEntry = directChild(mobStrings, "imgdir", Integer.toString(boss.mobId()));
            assertNotNull(stringEntry);
            assertEquals(stats.wzName, directChild(stringEntry, "string", "name").getAttribute("value"));

            Element mobData = parse(WZ_ROOT.resolve(Path.of("Mob.wz", boss.mobId() + ".img.xml")));
            Element info = directChild(mobData, "imgdir", "info");
            assertEquals(stats.level, intValue(info, "level"));
            assertEquals(stats.hp, intValue(info, "maxHP"));
            assertEquals(stats.pad, intValue(info, "PADamage"));
            assertEquals(stats.speed, intValue(info, "speed"));
            assertEquals(1, intValue(info, "boss"));
        }
    }

    @Test
    void everyConfiguredBossResolvesToCurrentV83BossData() throws Exception {
        Element mobStrings = parse(WZ_ROOT.resolve(Path.of("String.wz", "Mob.img.xml")));
        for (ForgeFmBossDefinition boss : ForgeFmBossDefinition.allDefinitions()) {
            Element stringEntry = directChild(mobStrings, "imgdir", Integer.toString(boss.mobId()));
            assertNotNull(stringEntry, boss.displayName());
            assertNotNull(directChild(stringEntry, "string", "name"), boss.displayName());

            Element mobData = parse(WZ_ROOT.resolve(Path.of("Mob.wz", boss.mobId() + ".img.xml")));
            Element info = directChild(mobData, "imgdir", "info");
            assertEquals(1, intValue(info, "boss"), boss.displayName());
            assertTrue(intValue(info, "level") > 0, boss.displayName());
            assertTrue(intValue(info, "maxHP") > 0, boss.displayName());
            assertTrue(intValue(info, "PADamage") > 0, boss.displayName());
        }
    }

    @Test
    void everyRoomHasTheConfiguredBossAndNpcFootholdsAwayFromPortals() throws Exception {
        for (int mapId : ForgeFmBossSpawnerService.bossRoomIds()) {
            if (mapId == ForgeFmBossSpawnerService.NATALIE_MAP_ID) continue;
            Element map = parse(WZ_ROOT.resolve(Path.of(
                    "Map.wz", "Map", "Map9", mapId + ".img.xml")));

            assertFoothold(map, ForgeFmBossSpawnerService.HROTHGAR_FOOTHOLD,
                    360, 450, 94, ForgeFmBossSpawnerService.HROTHGAR_POSITION.x);

            Element portals = directChild(map, "imgdir", "portal");
            for (Element portal : childElements(portals, "imgdir")) {
                Point portalPoint = new Point(intValue(portal, "x"), intValue(portal, "y"));
                assertTrue(portalPoint.distance(ForgeFmBossSpawnerService.HROTHGAR_POSITION) > 100,
                        "Hrothgar and its boss spawn are too close to a portal in " + mapId);
            }
        }
    }

    @Test
    void headlessHorsemanHasANativeKnownSafePhantomForestPlacement() throws Exception {
        Element map = parse(WZ_ROOT.resolve(Path.of(
                "Map.wz", "Map", "Map6", "610010011.img.xml")));
        Element lifeRoot = directChild(map, "imgdir", "life");
        Element headless = childElements(lifeRoot, "imgdir").stream()
                .filter(life -> "9400549".equals(stringValue(life, "id")))
                .findFirst()
                .orElse(null);

        assertNotNull(headless);
        assertEquals("m", stringValue(headless, "type"));
        assertEquals(789, intValue(headless, "x"));
        assertEquals(223, intValue(headless, "y"));
        assertEquals(17, intValue(headless, "fh"));
        assertEquals(238, intValue(headless, "cy"));
    }

    @Test
    void hrothgarNpcDataExistsInTheCurrentWz() throws Exception {
        Element npc = parse(WZ_ROOT.resolve(Path.of(
                "Npc.wz", ForgeFmBossSpawnerService.HROTHGAR_NPC_ID + ".img.xml")));
        assertNotNull(directChild(npc, "imgdir", "info"));
    }

    private static void assertFoothold(
            Element map,
            int footholdId,
            int expectedX1,
            int expectedX2,
            int expectedY,
            int pointX
    ) {
        Element footholdRoot = directChild(map, "imgdir", "foothold");
        Element match = null;
        for (Element layer : childElements(footholdRoot, "imgdir")) {
            for (Element category : childElements(layer, "imgdir")) {
                Element candidate = directChild(category, "imgdir", Integer.toString(footholdId));
                if (candidate != null) {
                    match = candidate;
                }
            }
        }
        assertNotNull(match, "Missing foothold " + footholdId);
        assertEquals(expectedX1, intValue(match, "x1"));
        assertEquals(expectedX2, intValue(match, "x2"));
        assertEquals(expectedY, intValue(match, "y1"));
        assertEquals(expectedY, intValue(match, "y2"));
        assertTrue(pointX > expectedX1 && pointX < expectedX2);
    }

    private static Element parse(Path path) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        Document document = factory.newDocumentBuilder().parse(path.toFile());
        return document.getDocumentElement();
    }

    @Test
    void salonHasOnlyNatalieAndItsBossGroundIsValid() throws Exception {
        Element map = parse(WZ_ROOT.resolve(Path.of("Map.wz", "Map", "Map1", "100000104.img.xml")));
        var life = childElements(directChild(map,"imgdir","life"),"imgdir");
        assertEquals(1,life.size());
        assertEquals("1012103",stringValue(life.getFirst(),"id"));
        assertFoothold(map,29,-400,400,182,7);
        Element fm = parse(WZ_ROOT.resolve(Path.of("Map.wz", "Map", "Map9", "910000000.img.xml")));
        assertTrue(childElements(directChild(fm,"imgdir","life"),"imgdir").stream()
                .noneMatch(n -> "9000069".equals(stringValue(n,"id"))));
    }

    private static Path resolveWzRoot() {
        String projectRoot = System.getProperty("forgems.projectRoot");
        if (projectRoot != null) return Path.of(projectRoot).resolve("wz");
        try {
            Path testClasses = Path.of(ForgeFmBossWzIntegrationTest.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI());
            return testClasses.getParent().getParent().resolve("wz");
        } catch (Exception e) {
            throw new IllegalStateException("Unable to locate Maven test classes", e);
        }
    }

    private static Element directChild(Element parent, String tagName, String name) {
        if (parent == null) {
            return null;
        }
        for (Element child : childElements(parent, tagName)) {
            if (child.getAttribute("name").equals(name)) {
                return child;
            }
        }
        return null;
    }

    private static List<Element> childElements(Element parent, String tagName) {
        List<Element> elements = new ArrayList<>();
        if (parent == null) {
            return elements;
        }
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Element element && element.getTagName().equals(tagName)) {
                elements.add(element);
            }
        }
        return elements;
    }

    private static int intValue(Element parent, String name) {
        Element value = directChild(parent, "int", name);
        if(value==null)value=directChild(parent,"float",name);
        if(value==null)value=directChild(parent,"double",name);
        if(value==null)value=directChild(parent,"long",name);
        if(value==null)value=directChild(parent,"short",name);
        if(value==null)value=directChild(parent,"string",name);
        assertNotNull(value, "Missing numeric property " + name);
        return (int)Double.parseDouble(value.getAttribute("value"));
    }

    private static String stringValue(Element parent, String name) {
        Element value = directChild(parent, "string", name);
        assertNotNull(value, "Missing string " + name);
        return value.getAttribute("value");
    }

    private record ExpectedStats(String wzName, int level, int hp, int pad, int speed) {
    }
}
