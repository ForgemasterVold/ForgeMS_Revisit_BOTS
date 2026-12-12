package server.maps.permanent;

import config.YamlConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.TimerManager;
import server.life.LifeFactory;
import server.life.Monster;
import server.life.MonsterListener;
import server.maps.MapleMap;
import server.maps.permanent.ForgePermanentSpawnDefinition.SpawnPoint;

import java.awt.Point;
import java.util.concurrent.ThreadLocalRandom;

/** Connects permanent FM definitions to Cosmic's normal map and monster APIs. */
public final class ForgePermanentSpawnService {
    static final long DEFAULT_MIN_DELAY_MILLIS = 15_000;
    static final long DEFAULT_MAX_DELAY_MILLIS = 35_000;

    private static final Logger log = LoggerFactory.getLogger(ForgePermanentSpawnService.class);

    private ForgePermanentSpawnService() {
    }

    public static void installIfConfigured(MapleMap map) {
        ForgePermanentSpawnDefinitions.find(map.getId()).ifPresent(definition -> {
            var owner = new java.util.concurrent.atomic.AtomicReference<ForgePermanentSpawnController>();
            ForgePermanentSpawnController controller = new ForgePermanentSpawnController(
                    definition,
                    (point, onKilled) -> { synchronized(map) { if(!owner.get().isDisposed()) spawn(map, point, onKilled); } },
                    (action, delay) -> {
                        var future = TimerManager.getInstance().schedule(action, delay);
                        return () -> future.cancel(false);
                    },
                    ForgePermanentSpawnService::nextConfiguredDelayMillis
            );
            owner.set(controller);
            map.installForgePermanentSpawnController(controller);
            log.info("Installed {} permanent FM mobs across {} floors in map {}",
                    definition.population(), definition.groups().size(), definition.mapId());
        });
    }

    static long randomDelayMillis(long configuredMin, long configuredMax) {
        DelayRange range = validateDelayRange(configuredMin, configuredMax);
        return ThreadLocalRandom.current().nextLong(range.minMillis(), range.maxMillis() + 1);
    }

    static DelayRange validateDelayRange(long configuredMin, long configuredMax) {
        if (configuredMin < 0 || configuredMax < configuredMin) {
            log.error("Invalid permanent FM respawn range {}-{} ms; using {}-{} ms",
                    configuredMin, configuredMax, DEFAULT_MIN_DELAY_MILLIS, DEFAULT_MAX_DELAY_MILLIS);
            return new DelayRange(DEFAULT_MIN_DELAY_MILLIS, DEFAULT_MAX_DELAY_MILLIS);
        }
        return new DelayRange(configuredMin, configuredMax);
    }

    private static long nextConfiguredDelayMillis() {
        return randomDelayMillis(
                YamlConfig.config.server.FORGE_FM_PERMANENT_SPAWN_MIN_DELAY,
                YamlConfig.config.server.FORGE_FM_PERMANENT_SPAWN_MAX_DELAY
        );
    }

    private static void spawn(MapleMap map, SpawnPoint point, Runnable onKilled) {
        Monster monster = LifeFactory.getMonster(point.mobId());
        if (monster == null) {
            throw new IllegalStateException("Unknown v83 mob ID " + point.mobId());
        }

        monster.setForgeTrainingMob(true);
        server.ForgeRebirthAreaBalance.apply(map.getId(),monster);
        monster.setPosition(new Point(point.x(), point.y()));
        monster.setCy(point.y());
        monster.setFh(point.foothold());
        monster.setRx0(point.rx0());
        monster.setRx1(point.rx1());
        monster.setF(point.facing());
        monster.addListener(new MonsterListener() {
            @Override
            public void monsterKilled(int animationTime) {
                onKilled.run();
            }

            @Override
            public void monsterDamaged(client.Character from, int trueDamage) {
            }

            @Override
            public void monsterHealed(int trueHeal) {
            }
        });
        map.spawnMonster(monster);
    }

    record DelayRange(long minMillis, long maxMillis) {
    }
}
