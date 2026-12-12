package client.command;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgeBossCommandRegistrationTest {

    @Test
    void playerAliasesUseDedicatedBossServiceAndLegacyDirectSpawnersAreRemoved() throws Exception {
        Path testClasses = Path.of(ForgeBossCommandRegistrationTest.class
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        Path sourcePath = testClasses.getParent().getParent().resolve(Path.of(
                "src", "main", "java", "client", "command", "CommandsExecutor.java"));
        String source = Files.readString(sourcePath);

        assertTrue(source.contains("addCommand(new String[]{\"zak\", \"zakum\"}, BossWarpCommands.Zakum.class);"));
        assertTrue(source.contains("addCommand(new String[]{\"ht\", \"horntail\"}, BossWarpCommands.Horntail.class);"));
        assertTrue(source.contains("addCommand(new String[]{\"pap\", \"papulatus\"}, BossWarpCommands.Papulatus.class);"));
        assertTrue(source.contains("addCommand(\"pianus\", BossWarpCommands.Pianus.class);"));
        assertTrue(source.contains("addCommand(\"balrog\", BossWarpCommands.Balrog.class);"));
        assertTrue(source.contains("addCommand(new String[]{\"crimsonbalrog\", \"crimson\"}, BossWarpCommands.CrimsonBalrog.class);"));

        assertTrue(!source.contains("spawnzakum"));
        assertTrue(!source.contains("spawnhorntail"));
        assertTrue(!source.contains("spawnpapulatus"));
        assertTrue(!source.contains("spawnpianus"));
    }
}
