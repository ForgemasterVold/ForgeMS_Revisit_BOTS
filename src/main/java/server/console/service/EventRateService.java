package server.console.service;

import client.Character;
import config.YamlConfig;
import net.server.Server;
import net.server.world.World;
import server.console.ConsoleActivityService;
import server.console.ConsoleAuditService;
import server.console.ConsolePermissions;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;
import service.GmEventService;
import tools.PacketCreator;

/** Runtime-only X2 EXP/Meso multiplier. Configured YAML base rates are never rewritten. */
public final class EventRateService {
    private static final EventRateService INSTANCE = new EventRateService();
    private volatile boolean x2Enabled;

    private EventRateService() {
    }

    public static EventRateService getInstance() {
        return INSTANCE;
    }

    public RateSnapshot snapshot() {
        int baseExp = baseExpRate(0);
        int baseMeso = baseMesoRate(0);
        World primaryWorld = Server.getInstance().getWorld(0);
        return new RateSnapshot(
                Availability.AVAILABLE,
                x2Enabled,
                baseExp,
                primaryWorld == null ? effective(baseExp) : primaryWorld.getExpRate(),
                baseMeso,
                primaryWorld == null ? effective(baseMeso) : primaryWorld.getMesoRate());
    }

    public ConsoleActionResult setX2Enabled(Character actor, boolean enabled) {
        if (actor == null) {
            return ConsoleActionResult.failure("The acting staff member is no longer online.");
        }
        return setX2Enabled(ConsoleActor.fromOnlineCharacter(actor), enabled);
    }

    public synchronized ConsoleActionResult setX2Enabled(ConsoleActor actor, boolean enabled) {
        if (!ConsolePermissions.canControlEvents(actor)) {
            return ConsoleActionResult.failure("The acting staff member cannot control events.");
        }
        if (x2Enabled == enabled) {
            return ConsoleActionResult.failure("X2 EXP and Meso is already " + (enabled ? "enabled" : "disabled") + ".");
        }

        for (World world : Server.getInstance().getWorlds()) {
            int worldId = world.getId();
            world.setExpRate(enabled ? multiplyByTwo(baseExpRate(worldId)) : baseExpRate(worldId));
            world.setMesoRate(enabled ? multiplyByTwo(baseMesoRate(worldId)) : baseMesoRate(worldId));
        }
        x2Enabled = enabled;
        String state = enabled ? "enabled" : "disabled";
        for (World world : Server.getInstance().getWorlds()) {
            world.broadcastPacket(PacketCreator.serverNotice(6,
                    "[ForgeMS] X2 EXP and Meso event has been " + state + "."));
        }
        ConsoleAuditService.getInstance().record(actor, "CONSOLE_X2_EVENT_" + state.toUpperCase(), null,
                "enabled=" + enabled + " baseRatesPreserved=true");
        ConsoleActivityService.getInstance().action(actor, state + " X2 EXP and Meso Event.");
        return ConsoleActionResult.success("X2 EXP and Meso Event " + state + ".");
    }

    public ConsoleActionResult startHostedEvent(
            ConsoleActor actor,
            GmEventService.HostedEvent event,
            int playerLimit
    ) {
        if (!ConsolePermissions.canControlEvents(actor)) {
            return ConsoleActionResult.failure("The acting staff member cannot control events.");
        }
        Character actingCharacter = findOnline(actor.characterId());
        if (actingCharacter == null) {
            return ConsoleActionResult.failure("The acting staff member is no longer online.");
        }
        GmEventService.EventResult result = GmEventService.getInstance()
                .startHostedEvent(actingCharacter, event, playerLimit);
        if (!result.success()) {
            return ConsoleActionResult.failure(result.message());
        }
        String details = "event=" + event.name() + " map=" + result.mapId()
                + " channel=" + result.channelId() + " limit=" + playerLimit;
        ConsoleAuditService.getInstance().record(actor, "CONSOLE_EVENT_START", null, details);
        ConsoleActivityService.getInstance().action(actor,
                "started " + result.eventName() + " registration on channel " + result.channelId() + ".");
        return ConsoleActionResult.success(result.message());
    }

    public ConsoleActionResult stopHostedEvent(ConsoleActor actor) {
        if (!ConsolePermissions.canControlEvents(actor)) {
            return ConsoleActionResult.failure("The acting staff member cannot control events.");
        }
        Character actingCharacter = findOnline(actor.characterId());
        if (actingCharacter == null) {
            return ConsoleActionResult.failure("The acting staff member is no longer online.");
        }
        GmEventService.EventResult result = GmEventService.getInstance().stop(actingCharacter);
        if (!result.success()) {
            return ConsoleActionResult.failure(result.message());
        }
        String details = "event=" + result.eventName() + " map=" + result.mapId()
                + " channel=" + result.channelId();
        ConsoleAuditService.getInstance().record(actor, "CONSOLE_EVENT_STOP", null, details);
        ConsoleActivityService.getInstance().action(actor,
                "stopped " + result.eventName() + " registration on channel " + result.channelId() + ".");
        return ConsoleActionResult.success(result.message());
    }

    public enum Availability { AVAILABLE }

    public record RateSnapshot(Availability availability, boolean x2Enabled,
                               int baseExpRate, int effectiveExpRate,
                               int baseMesoRate, int effectiveMesoRate) {}

    private static int baseExpRate(int worldId) {
        if (worldId < 0 || worldId >= YamlConfig.config.worlds.size()) return 1;
        return Math.max(1, YamlConfig.config.worlds.get(worldId).exp_rate);
    }

    private static int baseMesoRate(int worldId) {
        if (worldId < 0 || worldId >= YamlConfig.config.worlds.size()) return 1;
        return Math.max(1, YamlConfig.config.worlds.get(worldId).meso_rate);
    }

    private static int effective(int base) {
        return INSTANCE.x2Enabled ? multiplyByTwo(base) : base;
    }

    private static int multiplyByTwo(int value) {
        return value > Integer.MAX_VALUE / 2 ? Integer.MAX_VALUE : value * 2;
    }

    private static Character findOnline(int characterId) {
        for (World world : Server.getInstance().getWorlds()) {
            Character character = world.getPlayerStorage().getCharacterById(characterId);
            if (character != null && character.isLoggedinWorld()) {
                return character;
            }
        }
        return null;
    }
}
