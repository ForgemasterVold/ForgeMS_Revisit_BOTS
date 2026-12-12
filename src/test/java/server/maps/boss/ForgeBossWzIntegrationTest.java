package server.maps.boss;

import constants.id.MobId;
import org.junit.jupiter.api.Test;
import server.maps.FieldLimit;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgeBossWzIntegrationTest {
    private static final Path WZ_ROOT = resolveWzRoot();

    @Test
    void everyPermanentArenaAndOwnedMobExistsInTheLiveV83Xml() throws Exception {
        for (ForgeBossEncounter encounter : ForgeBossEncounter.all()) {
            Element map = parse(mapPath(encounter.mapId()));
            Element portals = directChild(map, "imgdir", "portal");
            assertNotNull(directChild(portals, "imgdir", "0"),
                    "Boss warp target needs portal 0 in map " + encounter.mapId());

            for (int mobId : encounter.ownedMobIds()) {
                Element mob = parse(WZ_ROOT.resolve(Path.of("Mob.wz", mobId + ".img.xml")));
                Element info = directChild(mob, "imgdir", "info");
                assertNotNull(info, "Missing Mob.wz info for permanent mob " + mobId);
                assertTrue(intValue(info, "maxHP") > 0, "Permanent boss component must have HP: " + mobId);
            }
        }
    }

    @Test
    void nativeMultipartReviveChainsMatchTheCompletionRules() throws Exception {
        assertRevivesTo(MobId.ZAKUM_1, MobId.ZAKUM_2);
        assertRevivesTo(MobId.ZAKUM_2, MobId.ZAKUM_3);
        assertRevivesTo(MobId.PAPULATUS_SPHERE, MobId.PAPULATUS_CLOCK);
        assertRevivesTo(MobId.PAPULATUS_CLOCK, MobId.PAPULATUS);
        assertRevivesTo(MobId.BALROG_LEFT_CLAW_TRIGGER, MobId.BALROG_LEFT_CLAW);
        assertRevivesTo(MobId.BALROG_LEFT_CLAW, MobId.BALROG_SEALED_LEFT_CLAW);
        assertRevivesTo(MobId.BALROG_RIGHT_CLAW, MobId.BALROG_SEALED_RIGHT_CLAW);
    }

    @Test
    void serviceRegistryOwnsAllLegacySummonSourcesThatCouldDuplicateBosses() throws Exception {
        for (ForgeBossEncounter encounter : ForgeBossEncounter.all()) {
            Element map = parse(mapPath(encounter.mapId()));
            Element reactorRoot = directChild(map, "imgdir", "reactor");
            Set<Integer> wzReactorIds = new HashSet<>();
            if (reactorRoot != null) {
                for (Element reactor : childElements(reactorRoot, "imgdir")) {
                    wzReactorIds.add(Integer.parseInt(
                            directChild(reactor, "string", "id").getAttribute("value")));
                }
            }
            assertTrue(wzReactorIds.containsAll(encounter.summoningReactorIds()),
                    "Configured summon reactors must exist in map " + encounter.mapId());
        }

        Element pianusMap = parse(mapPath(ForgeBossEncounter.PIANUS.mapId()));
        Element life = directChild(pianusMap, "imgdir", "life");
        Set<Integer> nativePianus = new HashSet<>();
        for (Element entry : childElements(life, "imgdir")) {
            Element type = directChild(entry, "string", "type");
            if (type != null && "m".equals(type.getAttribute("value"))) {
                nativePianus.add(Integer.parseInt(
                        directChild(entry, "string", "id").getAttribute("value")));
            }
        }
        assertEquals(Set.of(MobId.PIANUS_R, MobId.PIANUS_L), nativePianus);
        assertTrue(nativePianus.stream().allMatch(ForgeBossEncounter.PIANUS::suppressesNativeMob));
    }

    @Test
    void crimsonArenaIsACombatCapableFieldAndOwnsEveryNativeMonsterSource() throws Exception {
        ForgeBossEncounter crimson = ForgeBossEncounter.CRIMSON_BALROG;
        Element map = parse(mapPath(crimson.mapId()));
        Element info = directChild(map, "imgdir", "info");
        assertEquals(0, intValue(info, "fieldLimit"));

        Element life = directChild(map, "imgdir", "life");
        for (Element entry : childElements(life, "imgdir")) {
            Element type = directChild(entry, "string", "type");
            if (type != null && "m".equals(type.getAttribute("value"))) {
                int mobId = Integer.parseInt(
                        directChild(entry, "string", "id").getAttribute("value"));
                assertTrue(crimson.suppressesNativeMob(mobId),
                        "Unowned native monster " + mobId + " remains in the Crimson arena");
            }
        }

        Element originalEasyBalrog = parse(mapPath(105100400));
        int originalFieldLimit = intValue(directChild(originalEasyBalrog, "imgdir", "info"), "fieldLimit");
        assertEquals(271100, originalFieldLimit, "Retail Easy Balrog restrictions must remain untouched");
        assertTrue(FieldLimit.SUMMON.check(originalFieldLimit),
                "Cause audit must retain the client summon-skill restriction");
        assertTrue((originalFieldLimit & 0x40000) != 0,
                "Cause audit must retain the event map's summon-NPC restriction");
    }

    @Test
    void replacementZakumAndBalrogArenasHaveVerifiedCombatGeometry() throws Exception {
        Element zakumMap = parse(mapPath(ForgeBossEncounter.ZAKUM.mapId()));
        Element zakumInfo = directChild(zakumMap, "imgdir", "info");
        int zakumFieldLimit = intValue(zakumInfo, "fieldLimit");
        assertTrue(!FieldLimit.JUMP.check(zakumFieldLimit));
        assertTrue(!FieldLimit.MOVEMENTSKILLS.check(zakumFieldLimit));
        assertTrue(hasGroundFootholdAt(zakumMap, 0, 260),
                "Zakum must be centered on 240060100's bottom arena floor");

        Element balrogMap = parse(mapPath(ForgeBossEncounter.BALROG.mapId()));
        Element balrogInfo = directChild(balrogMap, "imgdir", "info");
        int balrogFieldLimit = intValue(balrogInfo, "fieldLimit");
        assertTrue(!FieldLimit.JUMP.check(balrogFieldLimit));
        assertTrue(!FieldLimit.MOVEMENTSKILLS.check(balrogFieldLimit));
        assertTrue(hasGroundFootholdAt(balrogMap, 270, -210),
                "Balrog must be centered on the former Zakum arena floor");

        Element originalBalrog = parse(mapPath(105100300));
        Element originalInfo = directChild(originalBalrog, "imgdir", "info");
        assertEquals(271100, intValue(originalInfo, "fieldLimit"));
        assertEquals(50, intValue(originalInfo, "decHP"));
        assertEquals("balog_summon", stringValue(originalInfo, "onFirstUserEnter"));
        assertEquals("balog_buff", stringValue(originalInfo, "onUserEnter"));
    }

    private static void assertRevivesTo(int sourceMobId, int targetMobId) throws Exception {
        Element mob = parse(WZ_ROOT.resolve(Path.of("Mob.wz", sourceMobId + ".img.xml")));
        Element info = directChild(mob, "imgdir", "info");
        Element revives = directChild(info, "imgdir", "revive");
        assertNotNull(revives, "Missing native revive chain for " + sourceMobId);
        assertTrue(childElements(revives, "int").stream()
                .anyMatch(value -> Integer.parseInt(value.getAttribute("value")) == targetMobId));
    }

    private static Path mapPath(int mapId) {
        String folder = "Map" + Integer.toString(mapId).charAt(0);
        return WZ_ROOT.resolve(Path.of("Map.wz", "Map", folder, mapId + ".img.xml"));
    }

    private static Element parse(Path path) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        Document document = factory.newDocumentBuilder().parse(path.toFile());
        return document.getDocumentElement();
    }

    private static Path resolveWzRoot() {
        try {
            Path testClasses = Path.of(ForgeBossWzIntegrationTest.class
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
        assertNotNull(value, "Missing integer " + name);
        return Integer.parseInt(value.getAttribute("value"));
    }

    private static String stringValue(Element parent, String name) {
        Element value = directChild(parent, "string", name);
        assertNotNull(value, "Missing string " + name);
        return value.getAttribute("value");
    }

    private static boolean hasGroundFootholdAt(Element map, int x, int y) {
        Element footholdRoot = directChild(map, "imgdir", "foothold");
        for (Element layer : childElements(footholdRoot, "imgdir")) {
            for (Element group : childElements(layer, "imgdir")) {
                for (Element foothold : childElements(group, "imgdir")) {
                    int x1 = intValue(foothold, "x1");
                    int y1 = intValue(foothold, "y1");
                    int x2 = intValue(foothold, "x2");
                    int y2 = intValue(foothold, "y2");
                    if (x1 == x2 || x < Math.min(x1, x2) || x > Math.max(x1, x2)) {
                        continue;
                    }
                    double ratio = (double) (x - x1) / (x2 - x1);
                    double footholdY = y1 + ratio * (y2 - y1);
                    if (Math.abs(footholdY - y) <= 1.0) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
