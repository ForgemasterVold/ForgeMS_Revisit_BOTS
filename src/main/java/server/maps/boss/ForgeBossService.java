package server.maps.boss;

import client.Character;
import constants.id.MobId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.TimerManager;
import server.life.LifeFactory;
import server.life.Monster;
import server.maps.MapleMap;
import server.maps.Reactor;

import java.awt.Point;
import java.util.Optional;
import java.util.concurrent.ScheduledFuture;

/** Connects the boss state machine to Cosmic's normal shared-map APIs. */
public final class ForgeBossService {
    private static final Logger log = LoggerFactory.getLogger(ForgeBossService.class);
    private static final long BALROG_LEFT_CLAW_RELEASE_MILLIS = 60_000;
    private static final long POST_COMPLETION_CLEANUP_MILLIS = 15_000;

    private ForgeBossService() {
    }

    public static void installIfConfigured(MapleMap map) {
        ForgeBossEncounter.findByMapId(map.getId()).ifPresent(encounter -> {
            MapleMapRuntime runtime = new MapleMapRuntime(map, encounter);
            ForgeBossController controller = new ForgeBossController(
                    encounter,
                    runtime,
                    (action, delay) -> {
                        ScheduledFuture<?> future = TimerManager.getInstance().schedule(action, delay);
                        return () -> future.cancel(false);
                    },
                    System::currentTimeMillis
            );

            if (encounter == ForgeBossEncounter.BALROG) {
                // These WZ fields point at expedition-only legacy hooks. The
                // permanent service owns this stable arena instead.
                map.setOnFirstUserEnter("");
                map.setOnUserEnter("");
            }

            for (Reactor reactor : map.getAllReactors()) {
                if (encounter.summoningReactorIds().contains(reactor.getId())) {
                    reactor.setAlive(false);
                    map.removeMapObject(reactor);
                }
            }

            map.installForgeBossController(controller);
            log.info("Installed permanent {} encounter in map {}",
                    encounter.displayName(), encounter.mapId());
        });
    }

    public static boolean suppressNativeSpawn(int mapId, int mobId) {
        return ForgeBossEncounter.findByMapId(mapId)
                .map(encounter -> encounter.suppressesNativeMob(mobId))
                .orElse(false);
    }

    public static Optional<ForgeBossStatus> status(MapleMap map) {
        return map.getForgeBossStatus();
    }

    private static Monster monster(int mobId) {
        Monster monster = LifeFactory.getMonster(mobId);
        if (monster == null) {
            throw new IllegalStateException("Unknown v83 boss mob ID " + mobId);
        }
        return monster;
    }

    private static final class MapleMapRuntime implements ForgeBossController.EncounterRuntime {
        private final MapleMap map;
        private final ForgeBossEncounter encounter;
        private ScheduledFuture<?> balrogReleaseTask;
        private ScheduledFuture<?> postCompletionCleanupTask;
        private volatile boolean disposed;

        private MapleMapRuntime(MapleMap map, ForgeBossEncounter encounter) {
            this.map = map;
            this.encounter = encounter;
        }

        @Override
        public boolean hasEncounterMonster() {
            return map.getAllMonsters().stream()
                    .anyMatch(monster -> encounter.isActiveMob(monster.getId()));
        }

        @Override
        public void spawnEncounter() {
            if (disposed || hasEncounterMonster()) {
                return;
            }

            cleanupOwnedMonsters();

            switch (encounter) {
                case ZAKUM -> spawnZakum();
                case HORNTAIL -> map.spawnHorntailOnGroundBelow(new Point(71, 260));
                case PAPULATUS -> map.spawnMonsterOnGroundBelow(
                        monster(MobId.PAPULATUS_SPHERE), new Point(-410, -400));
                case PIANUS -> map.spawnMonsterOnGroundBelow(
                        monster(MobId.PIANUS_R), new Point(568, 133));
                case BALROG -> spawnBalrog();
                case CRIMSON_BALROG -> map.spawnMonsterOnGroundBelow(
                        monster(MobId.CRIMSON_BALROG), new Point(0, 150));
            }
        }

        @Override
        public void encounterBecameActive() {
            cancelBalrogRelease();
            cancelPostCompletionCleanup();
            if (encounter == ForgeBossEncounter.BALROG
                    && map.getMonsterById(MobId.BALROG_LEFT_CLAW_TRIGGER) != null) {
                balrogReleaseTask = TimerManager.getInstance().schedule(
                        this::releaseBalrogLeftClaw,
                        BALROG_LEFT_CLAW_RELEASE_MILLIS
                );
            }
        }

        @Override
        public void makeBalrogBodyReal() {
            Monster body = map.getMonsterById(MobId.BALROG_BODY);
            if (body != null && body.isFake()) {
                map.makeMonsterReal(body);
            }
        }

        @Override
        public void cleanupAfterCompletion() {
            cancelBalrogRelease();
            cleanupOwnedMonsters();
            cancelPostCompletionCleanup();
            postCompletionCleanupTask = TimerManager.getInstance().schedule(
                    this::cleanupOwnedMonsters,
                    POST_COMPLETION_CLEANUP_MILLIS
            );
        }

        private void cleanupOwnedMonsters() {
            for (Monster monster : map.getAllMonsters()) {
                if (encounter.ownedMobIds().contains(monster.getId())) {
                    map.killMonster(monster, null, false, 0, (short) 0);
                }
            }
        }

        @Override
        public void dispose() {
            disposed = true;
            cancelBalrogRelease();
            cancelPostCompletionCleanup();
        }

        private void spawnZakum() {
            // 240060100's continuous bottom arena foothold runs from x=-450
            // through x=450 at y=260. Centering Zakum here keeps the body
            // grounded while preserving access to the elevated platforms.
            Point altar = new Point(0, 260);
            map.spawnFakeMonsterOnGroundBelow(monster(MobId.ZAKUM_1), altar);
            for (int mobId = MobId.ZAKUM_ARM_1; mobId <= MobId.ZAKUM_ARM_8; mobId++) {
                map.spawnMonsterOnGroundBelow(monster(mobId), altar);
            }
        }

        private void spawnBalrog() {
            // The former Zakum arena is combat-capable and has a continuous
            // floor around y=-210 with enough width for all Balrog parts.
            Point center = new Point(270, -210);
            map.spawnFakeMonsterOnGroundBelow(monster(MobId.BALROG_BODY), center);
            map.spawnMonsterOnGroundBelow(monster(MobId.BALROG_RIGHT_CLAW), center);
            map.spawnMonsterOnGroundBelow(monster(MobId.BALROG_LEFT_CLAW_TRIGGER), center);
        }

        private void releaseBalrogLeftClaw() {
            if (disposed) {
                return;
            }

            Monster trigger = map.getMonsterById(MobId.BALROG_LEFT_CLAW_TRIGGER);
            if (trigger == null) {
                return;
            }

            Character killer = map.getAllPlayers().stream().findFirst().orElse(null);
            if (killer != null) {
                // The native revive link transforms 8830006 into 8830001.
                map.killMonster(trigger, killer, false, 0, (short) 0);
            } else {
                // No player can observe the transition, so perform the same
                // revive explicitly instead of depending on kill credit.
                Point position = new Point(trigger.getPosition());
                map.killMonster(trigger, null, false, 0, (short) 0);
                if (map.getMonsterById(MobId.BALROG_LEFT_CLAW) == null) {
                    map.spawnMonsterOnGroundBelow(monster(MobId.BALROG_LEFT_CLAW), position);
                }
            }
        }

        private void cancelBalrogRelease() {
            if (balrogReleaseTask != null) {
                balrogReleaseTask.cancel(false);
                balrogReleaseTask = null;
            }
        }

        private void cancelPostCompletionCleanup() {
            if (postCompletionCleanupTask != null) {
                postCompletionCleanupTask.cancel(false);
                postCompletionCleanupTask = null;
            }
        }
    }
}
