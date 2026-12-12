package server.progression;

import client.BotClient;
import client.Character;
import net.server.Server;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.maps.MapleMap;
import soloMapling.ArtificialPlayer.BotGeneration;
import soloMapling.ArtificialPlayer.BotMapEntryResponder;
import soloMapling.ArtificialPlayer.BotSM;
import soloMapling.ArtificialPlayer.BotTypeManager;
import soloMapling.ArtificialPlayer.BotDecoratorSystem.BotDecorate;
import soloMapling.ArtificialPlayer.BotDecoratorSystem.BotDecorationQueue;
import soloMapling.ArtificialPlayer.BotDecoratorSystem.BotEquipChecker;
import soloMapling.ArtificialPlayer.BotMessagingSystem.CharacterStorage;
import soloMapling.ArtificialPlayer.GCMoveSystem.GCMovement;

import java.awt.Point;
import java.util.*;
import java.util.concurrent.*;

/** One serialized population queue; respawn repairs existing bots in place. */
public final class ForgeBotPopulationService {
    private static final Logger log = LoggerFactory.getLogger(ForgeBotPopulationService.class);
    private static final Object lock = new Object();
    private static final Map<String, Integer> occupants = new HashMap<>();
    private static final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "ForgeMS-bot-population");
        thread.setDaemon(true);
        return thread;
    });
    private static final Queue<ForgeBotPopulationPlan.Slot> queue = new ArrayDeque<>();
    private static ScheduledFuture<?> task;
    private static boolean running;
    private static boolean resetExisting;
    private static boolean initialized;
    private static int created, restarted, skipped, processed;
    private static String result = "Not started";
    private ForgeBotPopulationService() {}

    /** False means a wave is already active; repeated commands cannot duplicate it. */
    public static boolean request(boolean respawn) {
        return request(respawn, worker);
    }

    static boolean request(boolean respawn, ScheduledExecutorService scheduler) {
        synchronized (lock) {
            if (running) return false;
            queue.clear();
            queue.addAll(ForgeBotPopulationPlan.slots());
            resetExisting = respawn;
            created = restarted = skipped = processed = 0;
            running = true;
            result = respawn ? "Respawning in place" : "Filling missing slots";
            try {
                task = scheduler.scheduleWithFixedDelay(ForgeBotPopulationService::step, 0, 3, TimeUnit.SECONDS);
            } catch (RuntimeException failure) {
                running = false;
                queue.clear();
                result = "Unable to schedule population wave";
                throw failure;
            }
            return true;
        }
    }

    public static String status() {
        synchronized (lock) {
            return result + "; world 0/channel 1; assigned slots=" + occupants.size() + "/"
                    + ForgeBotPopulationPlan.slots().size() + "; processed=" + processed
                    + "; created=" + created + "; restarted=" + restarted + "; skipped=" + skipped
                    + "; queued=" + queue.size();
        }
    }

    private static void finish(String message) {
        synchronized (lock) {
            result = message;
            running = false;
            queue.clear();
            if (task != null) task.cancel(false);
        }
        log.info("ForgeMS bots: {}", status());
    }

    private static void step() {
        ForgeBotPopulationPlan.Slot slot;
        synchronized (lock) { slot = queue.poll(); }
        if (slot == null) { finish("Population wave complete"); return; }
        if (!Server.getInstance().isOnline()) { finish("Stopped: server offline"); return; }
        try {
            if (!initialized) {
                BotMapEntryResponder.register();
                BotDecorationQueue.start();
                BotEquipChecker.start();
                initialized = true;
            }
            populate(slot);
            synchronized (lock) { processed++; }
        } catch (Exception error) {
            log.error("ForgeMS bot population stopped at {}. Fix the error before retrying; existing bots are retained.", slot.name(), error);
            finish("Stopped on error at " + slot.name() + " (see server log)");
        }
    }

    private static void populate(ForgeBotPopulationPlan.Slot slot) {
        var channel = Server.getInstance().getChannel(0, 1);
        if (channel == null) throw new IllegalStateException("World 0/channel 1 is unavailable");
        Integer id;
        synchronized (lock) { id = occupants.get(slot.name()); }
        Character bot = id == null ? null : channel.getPlayerStorage().getCharacterById(id);
        if (bot != null && !(bot.getClient() instanceof BotClient))
            throw new IllegalStateException("Population slot points to a real player: " + id);
        if (bot != null && !resetExisting) return;
        MapleMap target = channel.getMapFactory().getMap(slot.mapId());
        // At most one bot per training room; don't crowd a room with 4+ humans.
        // Hold it in the FM instead; normal room policy can later choose a room.
        if (ForgeBotRoomPolicy.isTrainingRoom(target.getId()) && !ForgeBotRoomPolicy.canHostTrainingBot(target, bot))
            target = channel.getMapFactory().getMap(910000000);
        if (target.getPortal(0) == null) throw new IllegalStateException("No spawn portal in " + target.getId());
        BotTypeManager.BotType type = slot.role() == ForgeBotPopulationPlan.Role.SOCIAL
                ? BotTypeManager.BotType.SOCIAL_BOT : BotTypeManager.BotType.TRAINING_BOT;
        if (bot == null) {
            Point anchor = target.getPortal(0).getPosition();
            int spawnedId = BotGeneration.createBot(new Point(anchor), target,
                    BotDecorate.rollBaseClass(), slot.minLevel(), slot.maxLevel());
            // Record before starting its brain so a retry cannot duplicate the slot.
            synchronized (lock) { occupants.put(slot.name(), spawnedId); created++; }
            BotTypeManager.setAndStartBots(List.of(spawnedId), type);
            return;
        }
        synchronized (bot) {
            if (!ForgeBotActions.isManaged(bot) || bot.getParty() != null || bot.getTrade() != null
                    || bot.isChangingMaps() || bot.getEventInstance() != null
                    || bot.getJailExpirationTimeLeft() > 0) {
                synchronized (lock) { skipped++; }
                return;
            }
            BotSM brain = CharacterStorage.getBotById(bot.getId());
            if (brain != null) BotTypeManager.manuallyStopBot(bot);
            GCMovement.stop(bot);
            bot.healHpMp();
            bot.changeMap(target, target.getPortal(0));
            BotTypeManager.convertBotType(bot, type);
            synchronized (lock) { restarted++; }
        }
    }
}
