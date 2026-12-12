package client.command;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForgeCommandHierarchyTest {
    @Test
    void enforcesPlayerHonoredAndStaffPrefixes() {
        assertTrue(CommandsExecutor.acceptsHeadingForRank('@', 0));
        assertTrue(CommandsExecutor.acceptsHeadingForRank('@', 1));
        assertFalse(CommandsExecutor.acceptsHeadingForRank('!', 1));
        assertTrue(CommandsExecutor.acceptsHeadingForRank('!', 2));
        assertTrue(CommandsExecutor.acceptsHeadingForRank('!', 6));
        assertFalse(CommandsExecutor.acceptsHeadingForRank('@', 2));
    }

    @Test
    void registrationMatchesLockedForgeMsRoles() throws Exception {
        String source = Files.readString(sourceRoot().resolve("client/command/CommandsExecutor.java"));

        assertTrue(source.contains("addCommand(\"honored\", 1, HonoredCommand.class);"));
        assertTrue(source.contains("addCommand(\"rename\", 1, RenameCommand.class);"));
        assertTrue(source.contains("addCommand(new String[]{\"changetext\", \"textcolor\", \"text\"}, 1, ChatTextCommand.class);"));
        assertFalse(source.contains("addCommand(\"warn\", 1,"));
        assertFalse(source.contains("addCommand(\"dc\", 2,"));
        assertFalse(source.contains("addCommand(\"item\", 2,"));
        assertFalse(source.contains("addCommand(\"jail\", 2,"));

        assertTrue(source.contains("addCommand(\"history\", 2, HistoryCommand.class);"));
        assertTrue(source.contains("addCommand(\"whois\", 2, WhoIsCommand.class);"));
        assertTrue(source.contains("addCommand(\"watch\", 2, WatchCommand.class);"));
        assertTrue(source.contains("addCommand(\"note\", 2, NoteCommand.class);"));
        assertTrue(source.contains("addCommand(\"unstuck\", 2, UnstuckCommand.class);"));

        assertTrue(source.contains("addCommand(\"warn\", 3, WarnCommand.class);"));
        assertTrue(source.contains("addCommand(\"dc\", 3, DcCommand.class);"));
        assertTrue(source.contains("addCommand(\"item\", 3, ItemCommand.class);"));
        assertTrue(source.contains("addCommand(\"jail\", 3, JailCommand.class);"));

        assertTrue(source.contains("addCommand(\"npc\", 4, NpcCommand.class);"));
        assertTrue(source.contains("addCommand(\"reloaddrops\", 4, ReloadDropsCommand.class);"));
        assertTrue(source.contains("addCommand(\"reloadshops\", 4, ReloadShopsCommand.class);"));

        assertTrue(source.contains("addCommand(\"saveall\", 5, SaveAllCommand.class);"));
        assertTrue(source.contains("addCommand(\"shutdown\", 5, ShutdownCommand.class);"));
        assertTrue(source.contains("addCommand(\"addchannel\", 5, ServerAddChannelCommand.class);"));

        assertTrue(source.contains("addCommand(\"setgmlevel\", 6, SetGmLevelCommand.class);"));
        assertTrue(source.contains("addCommand(\"addworld\", 6, ServerAddWorldCommand.class);"));
        assertFalse(source.contains("addCommand(\"shutdown\", 6,"));
    }

    @Test
    void commandClassesLiveInTheirDeclaredNumericPackage() throws Exception {
        Path commands = sourceRoot().resolve("client/command/commands");
        for (int level = 0; level <= 6; level++) {
            Path directory = commands.resolve("gm" + level);
            try (var files = Files.list(directory)) {
                int expected = level;
                files.filter(path -> path.toString().endsWith(".java")).forEach(path -> {
                    try {
                        String source = Files.readString(path);
                        assertTrue(source.contains("package client.command.commands.gm" + expected + ";"),
                                () -> path + " declares the wrong GM package");
                    } catch (Exception exception) {
                        throw new RuntimeException(exception);
                    }
                });
            }
        }
    }

    @Test
    void removedLegacyAndDuplicateCommandsStayRemoved() {
        Path commands = sourceRoot().resolve("client/command/commands");
        assertFalse(Files.exists(commands.resolve("gm2/GachaListCommand.java")));
        assertFalse(Files.exists(commands.resolve("gm2/LootCommand.java")));
        assertFalse(Files.exists(commands.resolve("gm2/RechargeCommand.java")));
        assertFalse(Files.exists(commands.resolve("gm4/ZakumCommand.java")));
        assertFalse(Files.exists(commands.resolve("gm4/HorntailCommand.java")));
        assertFalse(Files.exists(commands.resolve("gm4/PapCommand.java")));
        assertFalse(Files.exists(commands.resolve("gm4/PianusCommand.java")));
        assertFalse(Files.exists(commands.resolve("gm4/PinkbeanCommand.java")));
    }

    private static Path sourceRoot() {
        try {
            Path testClasses = Path.of(ForgeCommandHierarchyTest.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI());
            return testClasses.getParent().getParent().resolve(Path.of("src", "main", "java"));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
