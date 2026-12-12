package client.command.commands.gm2;

import client.Character;
import client.Client;
import client.command.Command;
import client.command.commands.ForgeEconomyConstants;
import constants.game.GameConstants;
import model.RankingEntry;
import model.RankingType;
import net.server.Server;
import net.server.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.ForgeHealthService;
import service.RankingService;

import java.util.Locale;
import java.util.Optional;

public class ForgeCheckCommand extends Command {
    private static final Logger log = LoggerFactory.getLogger(ForgeCheckCommand.class);
    {
        setDescription("Check ForgeMS server systems or an online player's Forge status.");
    }

    @Override
    public void execute(Client client, String[] params) {
        if (params.length == 0) {
            showServerReport(client.getPlayer());
            return;
        }
        if (params.length != 1) {
            client.getPlayer().dropMessage(5, "Syntax: !forgecheck [online-player-name]");
            return;
        }

        Character target = findOnlineCharacter(params[0]);
        if (target == null) {
            client.getPlayer().dropMessage(5, "Player is not currently online.");
            return;
        }
        showPlayerReport(client.getPlayer(), target);
    }

    private void showServerReport(Character viewer) {
        ForgeHealthService.ForgeHealthSnapshot status = ForgeHealthService.getInstance().snapshot();
        viewer.dropMessage(6, "[ForgeMS Server Check]");
        line(viewer, "Database", status.database().displayValue());
        line(viewer, "Ranking Service", status.rankingService().displayValue());
        line(viewer, "Gold Leaf Tracking", status.goldLeafTracking().displayValue());
        line(viewer, "Rebirth Tracking", status.rebirthTracking().displayValue());
        line(viewer, "Belt Progression", status.beltProgression().displayValue());
        line(viewer, "MSI Progression", status.msiProgression().displayValue());
        line(viewer, "Auto Rebirth", status.autoRebirth().displayValue());
        line(viewer, "Auto Gold Leaf", status.autoGoldLeaf().displayValue());
        line(viewer, "Boss Service", status.bossService().displayValue());
        line(viewer, "FM Boss Spawner", status.fmBossSpawnerService().displayValue());
        line(viewer, "X2 Event", status.x2Event().displayValue());
        line(viewer, "EXP Rate", status.baseExpRate() + "x base / "
                + status.effectiveExpRate() + "x effective");
        line(viewer, "Meso Rate", status.baseMesoRate() + "x base / "
                + status.effectiveMesoRate() + "x effective");
        line(viewer, "Players Online", Integer.toString(status.playersOnline()));
        line(viewer, "Server Uptime", ForgeHealthService.formatUptime(status.uptimeMillis()));
    }

    private void showPlayerReport(Character viewer, Character target) {
        viewer.dropMessage(6, "[ForgeMS Player Check: " + target.getName() + "]");
        line(viewer, "Character", target.getName());
        line(viewer, "Character ID", Integer.toString(target.getId()));
        line(viewer, "Level", Integer.toString(target.getLevel()));
        line(viewer, "Job", GameConstants.getJobName(target.getJob().getId())
                + " (" + target.getJob().getId() + ")");
        line(viewer, "Map", Integer.toString(target.getMapId()));
        line(viewer, "Channel", Integer.toString(target.getClient().getChannel()));
        line(viewer, "Rebirths", formatNumber(target.getReborns()));
        line(viewer, "Rebirth Rank", playerRank(target, RankingType.REBIRTHS));
        line(viewer, "Mesos", formatNumber(target.getMeso()));
        line(viewer, "Current Gold Leaves", formatNumber(
                target.getItemQuantity(ForgeEconomyConstants.GOLDEN_MAPLE_LEAF_ID, false)));
        line(viewer, "Lifetime Gold Leaves", formatNumber(target.getLifetimeGoldLeavesEarned()));
        line(viewer, "Gold Leaf Rank", playerRank(target, RankingType.LIFETIME_GOLD_LEAVES_EARNED));
        line(viewer, "AutoRB", target.isAutoRebirth() ? "Enabled" : "Disabled");
        line(viewer, "AutoGL", target.isAutoGoldLeaf() ? "Enabled" : "Disabled");
    }

    private String playerRank(Character target, RankingType rankingType) {
        return check(rankingType.name() + " rank", () -> {
            Optional<RankingEntry> entry = RankingService.getInstance().getPlayerRank(target.getId(), rankingType);
            return entry.map(value -> "#" + value.rank()).orElse("N/A");
        });
    }

    private Character findOnlineCharacter(String name) {
        for (World world : Server.getInstance().getWorlds()) {
            Character character = world.getPlayerStorage().getCharacterByName(name);
            if (character != null) {
                return character;
            }
        }
        return null;
    }

    private String formatNumber(long value) {
        return String.format(Locale.US, "%,d", value);
    }

    private void line(Character viewer, String label, String value) {
        viewer.dropMessage(6, "%-22s %s".formatted(label + ":", value));
    }

    private String check(String name, CheckedSupplier supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            log.error("ForgeCheck {} check failed", name, e);
            return "ERROR";
        }
    }

    @FunctionalInterface
    private interface CheckedSupplier {
        String get() throws Exception;
    }
}
