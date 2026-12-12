package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.Skill;
import client.SkillFactory;
import client.command.Command;
import client.keybind.KeyBinding;
import constants.skills.UniversalFlashJump;
import tools.PacketCreator;

import java.util.Locale;
import java.util.Map;

/** Explicit, non-destructive-by-default binding for the cross-job entitlement. */
public final class FlashJumpCommand extends Command {
    private static final Map<String, Integer> KEYS = Map.of(
            "X", 45, "C", 46, "V", 47, "SPACE", 57);

    public FlashJumpCommand() {
        setDescription("Bind universal Flash Jump: flashjump CTRL|X|C|V|SPACE [replace].");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character player = client.getPlayer();
        if (params.length < 1 || params.length > 2
                || (params.length == 2 && !params[1].equalsIgnoreCase("replace"))) {
            player.dropMessage(5, "Usage: @flashjump CTRL|X|C|V|SPACE [replace]. A patched client is required for unlimited airborne casts.");
            return;
        }
        String name = params[0].toUpperCase(Locale.ROOT);
        if (name.equals("CTRL")) {
            Skill skill = SkillFactory.getSkill(UniversalFlashJump.SKILL_ID);
            if (skill == null) {
                player.dropMessage(5, "Flash Jump skill data is unavailable. No key binding was changed.");
                return;
            }
            player.changeSkillLevel(skill, (byte) skill.getMaxLevel(), skill.getMaxLevel(), -1);
            // Native Jump action, not a skill binding: grounded Ctrl must jump.
            // The matching client converts subsequent airborne Jumps to FJ.
            player.changeKeybinding(29, new KeyBinding(5, 53));
            client.sendPacket(PacketCreator.getKeymap(player.getKeymap()));
            player.dropMessage(5, "Ctrl bound to Jump: jump normally from the ground, then press again for repeated airborne Flash Jump. Requires the matching ForgeMS client.");
            return;
        }
        Integer key = KEYS.get(name);
        if (key == null) {
            player.dropMessage(5, "Choose CTRL, X, C, V, or SPACE. Example: @flashjump X");
            return;
        }
        KeyBinding previous = player.getKeymap().get(key);
        boolean alreadyBound = previous != null && previous.getType() == 1
                && previous.getAction() == UniversalFlashJump.SKILL_ID;
        if (previous != null && previous.getType() != 0 && !alreadyBound && params.length != 2) {
            player.dropMessage(5, name + " already has a binding. To replace it explicitly, use @flashjump " + name + " replace.");
            return;
        }
        Skill skill = SkillFactory.getSkill(UniversalFlashJump.SKILL_ID);
        if (skill == null) {
            player.dropMessage(5, "Flash Jump skill data is unavailable. No key binding was changed.");
            return;
        }
        player.changeSkillLevel(skill, (byte) skill.getMaxLevel(), skill.getMaxLevel(), -1);
        player.changeKeybinding(key, new KeyBinding(1, UniversalFlashJump.SKILL_ID));
        client.sendPacket(PacketCreator.getKeymap(player.getKeymap()));
        player.dropMessage(5, "Flash Jump bound to " + name + ". Jump first, then use this key repeatedly while airborne. This is a separate skill key, not automatic double-tap Jump.");
    }
}
