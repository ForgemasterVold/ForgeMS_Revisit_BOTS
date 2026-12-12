package client;

import constants.skills.UniversalFlashJump;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class UniversalFlashJumpWzIntegrationTest {
    @Test
    void liveV83SkillDataContainsTheTwentyLevelDoubleJumpEffect() throws Exception {
        Path skillXml = resolveWzRoot().resolve(Path.of("Skill.wz", "411.img.xml"));
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        Document document = factory.newDocumentBuilder().parse(skillXml.toFile());

        Element skill = findNamed(document.getDocumentElement(), "imgdir",
                Integer.toString(UniversalFlashJump.SKILL_ID));
        assertNotNull(skill);
        Element levels = directChild(skill, "imgdir", "level");
        assertNotNull(levels);

        Element maxLevel = directChild(levels, "imgdir", "20");
        assertNotNull(maxLevel);
        assertEquals("h20", directChild(maxLevel, "string", "hs").getAttribute("value"));
    }

    private static Path resolveWzRoot() {
        try {
            Path testClasses = Path.of(UniversalFlashJumpWzIntegrationTest.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI());
            return testClasses.getParent().getParent().resolve("wz");
        } catch (Exception e) {
            throw new IllegalStateException("Unable to locate Maven test classes", e);
        }
    }

    private static Element findNamed(Element parent, String tagName, String name) {
        if (parent.getTagName().equals(tagName) && parent.getAttribute("name").equals(name)) {
            return parent;
        }
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element child) {
                Element match = findNamed(child, tagName, name);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    private static Element directChild(Element parent, String tagName, String name) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node instanceof Element child
                    && child.getTagName().equals(tagName)
                    && child.getAttribute("name").equals(name)) {
                return child;
            }
        }
        return null;
    }
}
