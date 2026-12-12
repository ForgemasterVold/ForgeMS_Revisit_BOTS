package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.command.Command;
import server.maps.MapleMap;
import server.maps.boss.ForgeBossEncounter;
import server.maps.boss.ForgeBossService;
import server.maps.boss.ForgeBossStatus;

/** Player-facing warps into the shared permanent boss arenas. */
public final class BossWarpCommands {
    private BossWarpCommands() {
    }

    private abstract static class BossWarpCommand extends Command {
        private final ForgeBossEncounter encounter;

        private BossWarpCommand(ForgeBossEncounter encounter) {
            this.encounter = encounter;
            setDescription("Warp to the shared " + encounter.displayName() + " arena.");
        }

        @Override
        public final void execute(Client client, String[] params) {
            Character player = client.getPlayer();
            if (player.getTrade() != null) {
                player.dropMessage(5, "You cannot warp to a boss while trading.");
                return;
            }
            if (player.getJailExpirationTimeLeft() > 0) {
                player.dropMessage(5, "You cannot warp to a boss while jailed.");
                return;
            }
            if (player.isChangingMaps()) {
                return;
            }

            MapleMap target = client.getChannelServer()
                    .getMapFactory()
                    .getMap(encounter.mapId());
            if (!server.progression.ForgeTravelService.boss(player, encounter)) return;

            ForgeBossService.status(target)
                    .filter(status -> status.state() == ForgeBossStatus.State.COOLDOWN)
                    .ifPresent(status -> {
                        long seconds = (status.remainingMillis() + 999) / 1_000;
                        player.dropMessage(5, encounter.displayName()
                                + " has been defeated and will respawn in " + seconds + " seconds.");
                    });
        }
    }

    public static final class Zakum extends BossWarpCommand {
        public Zakum() {
            super(ForgeBossEncounter.ZAKUM);
        }
    }

    public static final class Horntail extends BossWarpCommand {
        public Horntail() {
            super(ForgeBossEncounter.HORNTAIL);
        }
    }

    public static final class Papulatus extends BossWarpCommand {
        public Papulatus() {
            super(ForgeBossEncounter.PAPULATUS);
        }
    }

    public static final class Pianus extends BossWarpCommand {
        public Pianus() {
            super(ForgeBossEncounter.PIANUS);
        }
    }

    public static final class Balrog extends BossWarpCommand {
        public Balrog() {
            super(ForgeBossEncounter.BALROG);
        }
    }

    public static final class CrimsonBalrog extends BossWarpCommand {
        public CrimsonBalrog() {
            super(ForgeBossEncounter.CRIMSON_BALROG);
        }
    }
}
