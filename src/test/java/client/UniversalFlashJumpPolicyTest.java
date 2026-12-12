package client;

import constants.skills.Hermit;
import constants.skills.UniversalFlashJump;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UniversalFlashJumpPolicyTest {
    @Test
    void usesHermitFlashJumpAsTheUniversalMovementSkill() {
        assertEquals(Hermit.FLASH_JUMP, UniversalFlashJump.SKILL_ID);
        assertEquals(4111006, UniversalFlashJump.SKILL_ID);
    }

    @Test
    void spawnPacketsAlwaysKeepTheCharactersRealJob() throws Exception {
        String packetCreator = Files.readString(sourceRoot().resolve("tools/PacketCreator.java"));
        assertEquals(-1, packetCreator.indexOf("thirdPartyJobId"));
        org.junit.jupiter.api.Assertions.assertTrue(
                packetCreator.contains("p.writeShort(chr.getJob().getId());"));
    }

    private static Path sourceRoot() {
        String configured=System.getProperty("forgems.projectRoot");
        if(configured!=null)return Path.of(configured,"src","main","java");
        try {
            Path testClasses = Path.of(UniversalFlashJumpPolicyTest.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI());
            return testClasses.getParent().getParent().resolve(Path.of("src", "main", "java"));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
