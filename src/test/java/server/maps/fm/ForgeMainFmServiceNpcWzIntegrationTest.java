package server.maps.fm;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.Point;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgeMainFmServiceNpcWzIntegrationTest {
    private static final Path PROJECT_ROOT = resolveProjectRoot();
    private static final Path WZ_ROOT = PROJECT_ROOT.resolve("wz");

    @Test
    void layoutUsesNineUniqueCurrentNpcIdsWithWorkingScriptFiles() throws Exception {
        assertEquals(9, ForgeMainFmServiceNpc.layout().size());
        Set<Integer> ids = new HashSet<>();

        for (ForgeMainFmServiceNpc definition : ForgeMainFmServiceNpc.layout()) {
            assertTrue(ids.add(definition.npcId()), "Duplicate service NPC " + definition.npcId());
            assertTrue(Files.isRegularFile(PROJECT_ROOT.resolve(Path.of(
                    "wz", "Npc.wz", definition.npcId() + ".img.xml"))) || Files.isRegularFile(PROJECT_ROOT.resolve(Path.of(
                    "wz", "Npc.wz", String.format("%07d.img.xml",definition.npcId())))));
            assertTrue(Files.isRegularFile(PROJECT_ROOT.resolve(Path.of(
                    "scripts", "npc", definition.scriptName() + ".js"))));
        }

        String olafScript = Files.readString(PROJECT_ROOT.resolve(Path.of("scripts", "npc", "1002101.js")));
        assertTrue(olafScript.contains("openShopNPC(9201060)"),
                "Olaf must open the same authoritative Quick Shop used by @qshop");
    }

    @Test
    void physicalNpcBindingsMatchTheCurrentForgeCommands() throws Exception {
        assertCommandContains("TaxiCommand.java", "1012000");
        assertCommandContains("JobCommand.java", "9200000");
        assertCommandContains("BeltCommand.java", "1022003");
        assertCommandContains("MsiCommand.java", "1022004");
        assertCommandContains("QShopCommand.java", "9201060");
        assertCommandContains("StyleCommand.java", "9120101");
    }

    @Test
    void everyPlacementUsesItsDeclaredFootholdAndAvoidsPrimaryPortalsAndOtherServices() throws Exception {
        Element map = parse(WZ_ROOT.resolve(Path.of(
                "Map.wz", "Map", "Map9", "910000000.img.xml")));
        Map<Integer, FootholdData> footholds = footholds(map);

        for (ForgeMainFmServiceNpc definition : ForgeMainFmServiceNpc.layout()) {
            FootholdData foothold = footholds.get(definition.foothold());
            assertNotNull(foothold, "Missing foothold " + definition.foothold());
            Point point = definition.position();
            assertTrue(point.x >= Math.min(foothold.x1, foothold.x2)
                            && point.x <= Math.max(foothold.x1, foothold.x2),
                    definition.serviceName() + " is outside foothold " + definition.foothold());
            assertTrue(Math.abs(point.y - foothold.yAt(point.x)) <= 3,
                    definition.serviceName() + " is floating or buried");
        }

        List<ForgeMainFmServiceNpc> definitions = ForgeMainFmServiceNpc.layout();
        for (int i = 0; i < definitions.size(); i++) {
            for (int j = i + 1; j < definitions.size(); j++) {
                assertTrue(definitions.get(i).position().distance(definitions.get(j).position()) > 100,
                        definitions.get(i).serviceName() + " overlaps " + definitions.get(j).serviceName());
            }
        }

        Element portalRoot = directChild(map, "imgdir", "portal");
        for (Element portal : childElements(portalRoot, "imgdir")) {
            int portalType = intValue(portal, "pt");
            if (portalType != 0 && portalType != 1 && portalType != 7) {
                continue;
            }
            Point portalPoint = new Point(intValue(portal, "x"), intValue(portal, "y"));
            for (ForgeMainFmServiceNpc definition : definitions) {
                assertTrue(portalPoint.distance(definition.position()) > 100,
                        definition.serviceName() + " is too close to primary portal "
                                + stringValue(portal, "pn"));
            }
        }
    }

    private static Map<Integer, FootholdData> footholds(Element map) {
        Map<Integer, FootholdData> footholds = new HashMap<>();
        Element root = directChild(map, "imgdir", "foothold");
        for (Element layer : childElements(root, "imgdir")) {
            for (Element category : childElements(layer, "imgdir")) {
                for (Element foothold : childElements(category, "imgdir")) {
                    footholds.put(Integer.parseInt(foothold.getAttribute("name")), new FootholdData(
                            intValue(foothold, "x1"), intValue(foothold, "y1"),
                            intValue(foothold, "x2"), intValue(foothold, "y2")));
                }
            }
        }
        return footholds;
    }

    private record FootholdData(int x1, int y1, int x2, int y2) {
        private int yAt(int x) {
            if (x1 == x2 || y1 == y2) {
                return y1;
            }
            return (int) Math.round(y1 + (y2 - y1) * ((x - x1) / (double) (x2 - x1)));
        }
    }

    private static Path resolveProjectRoot() {
        String configured = System.getProperty("forgems.projectRoot");
        if (configured != null) return Path.of(configured);
        try {
            Path testClasses = Path.of(ForgeMainFmServiceNpcWzIntegrationTest.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI());
            return testClasses.getParent().getParent();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to locate Maven project root", e);
        }
    }

    private static void assertCommandContains(String fileName, String expectedBinding) throws Exception {
        Path command = PROJECT_ROOT.resolve(Path.of(
                "src", "main", "java", "client", "command", "commands", "gm0", fileName));
        assertTrue(Files.readString(command).contains(expectedBinding),
                fileName + " lost service binding " + expectedBinding);
    }

    private static Element parse(Path path) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        Document document = factory.newDocumentBuilder().parse(path.toFile());
        return document.getDocumentElement();
    }

    private static Element directChild(Element parent, String tagName, String name) {
        if (parent == null) {
            return null;
        }
        for (Element child : childElements(parent, tagName)) {
            if (name.equals(child.getAttribute("name"))) {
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
            if (child instanceof Element element && tagName.equals(element.getTagName())) {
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
        return value == null ? "" : value.getAttribute("value");
    }
}
