package server.maps.permanent;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import server.maps.permanent.ForgePermanentSpawnDefinition.SpawnPoint;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static server.maps.permanent.ForgePermanentSpawnDefinitions.*;

class ForgePermanentSpawnWzIntegrationTest {
    private static final Path WZ_ROOT = resolveWzRoot();

    @Test
    void everyConfiguredMobIdExistsInTheCurrentV83WzXml() throws Exception {
        Map<Integer, String> expectedNames = new LinkedHashMap<>();
        expectedNames.put(GREEN_SNAIL, "Snail");
        expectedNames.put(BLUE_SNAIL, "Blue Snail");
        expectedNames.put(RED_SNAIL, "Red Snail");
        expectedNames.put(ORANGE_MUSHROOM, "Orange Mushroom");
        expectedNames.put(SLIME, "Slime");
        expectedNames.put(MANO, "Mano");
        expectedNames.put(SILVER_SLIME, "Silver Slime");
        expectedNames.put(GHOST_PIRATE, "Ghost Pirate");
        expectedNames.put(DUAL_GHOST_PIRATE, "Dual Ghost Pirate");
        expectedNames.put(SKELEGON, "Skelegon");
        expectedNames.put(ELDER_SKELEGON, "Skelosaurus");

        Element mobStrings = parse(WZ_ROOT.resolve(Path.of("String.wz", "Mob.img.xml")));
        for (Map.Entry<Integer, String> expected : expectedNames.entrySet()) {
            int mobId = expected.getKey();
            Element stringEntry = directChild(mobStrings, "imgdir", Integer.toString(mobId));
            assertNotNull(stringEntry, "Missing configured v83 String.wz entry " + mobId);
            assertEquals(expected.getValue(), directChild(stringEntry, "string", "name").getAttribute("value").trim());

            String mobFileName = "%07d.img.xml".formatted(mobId);
            Element mobData = parse(WZ_ROOT.resolve(Path.of("Mob.wz", mobFileName)));
            Element info = directChild(mobData, "imgdir", "info");
            assertNotNull(info, "Missing configured v83 Mob.wz info " + mobId);
            assertTrue(intValue(info, "maxHP") > 0, "Configured mob must have normal combat stats");
        }
    }

    @Test
    void everyConfiguredPointMatchesTheActualFmMapFootholdXml() throws Exception {
        for (ForgePermanentSpawnDefinition definition : ForgePermanentSpawnDefinitions.all()) {
            Path mapPath = WZ_ROOT.resolve(Path.of("Map.wz", "Map", "Map9",
                    definition.mapId() + ".img.xml"));
            Element mapData = parse(mapPath);
            Element life = directChild(mapData, "imgdir", "life");
            assertNotNull(life, "Missing FM life data " + definition.mapId());
            assertTrue(childElements(life, "imgdir").isEmpty(),
                    "Permanent FM map must not also contain WZ monster spawns");

            for (var group : definition.groups()) {
                for (SpawnPoint point : group.spawnPoints()) {
                    assertPointMatchesFoothold(mapData, point);
                }
            }
        }
    }

    @Test
    void fm3HasNoWzMonsterSpawnsAndUsesThePermanentSilverSlimeDefinition() throws Exception {
        assertTrue(ForgePermanentSpawnDefinitions.find(FM3).isPresent());

        Element mapData = parse(WZ_ROOT.resolve(Path.of("Map.wz", "Map", "Map9",
                FM3 + ".img.xml")));
        Element life = directChild(mapData, "imgdir", "life");
        assertNotNull(life, "Missing FM3 life data");
        assertTrue(childElements(life, "imgdir").isEmpty(),
                "FM3 must stay free of WZ monster spawns so the permanent Silver Slime controller is authoritative");
    }

    private static void assertPointMatchesFoothold(Element mapData, SpawnPoint point) {
        Element footholdRoot = directChild(mapData, "imgdir", "foothold");
        Element matchingFoothold = null;
        for (Element footholdLayer : childElements(footholdRoot, "imgdir")) {
            for (Element footholdCategory : childElements(footholdLayer, "imgdir")) {
                for (Element foothold : childElements(footholdCategory, "imgdir")) {
                    if (foothold.getAttribute("name").equals(Integer.toString(point.foothold()))) {
                        assertFalse(matchingFoothold != null,
                                "Foothold ID must be unique in FM map: " + point.foothold());
                        matchingFoothold = foothold;
                    }
                }
            }
        }

        assertNotNull(matchingFoothold, "Missing FM foothold " + point.foothold());
        int x1 = intValue(matchingFoothold, "x1");
        int x2 = intValue(matchingFoothold, "x2");
        int y1 = intValue(matchingFoothold, "y1");
        int y2 = intValue(matchingFoothold, "y2");

        assertTrue(point.x() > Math.min(x1, x2) && point.x() < Math.max(x1, x2),
                "Spawn x must be strictly inside its actual WZ foothold");
        assertEquals(point.y(), y1);
        assertEquals(point.y(), y2);
    }

    private static Element parse(Path path) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        Document document = factory.newDocumentBuilder().parse(path.toFile());
        return document.getDocumentElement();
    }

    private static Path resolveWzRoot() {
        String configured = System.getProperty("forgems.projectRoot");
        if(configured != null) return Path.of(configured).resolve("wz");
        Path testClasses;
        try {
            testClasses = Path.of(ForgePermanentSpawnWzIntegrationTest.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (Exception e) {
            throw new IllegalStateException("Unable to locate Maven test classes", e);
        }
        Path projectRoot = testClasses.getParent().getParent();
        return projectRoot.resolve("wz");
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
        assertNotNull(value, "Missing integer " + name);
        return Integer.parseInt(value.getAttribute("value"));
    }
}
