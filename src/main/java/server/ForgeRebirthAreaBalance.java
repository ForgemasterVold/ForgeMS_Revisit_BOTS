package server;
import server.life.Monster;

/** Per-instance rebirth tier tuning. Native monsters in other areas are unaffected. */
public final class ForgeRebirthAreaBalance {
 private ForgeRebirthAreaBalance(){}
 public static int tier(int mapId){if(mapId>=910000007&&mapId<=910000012)return 75;if(mapId>=910000013&&mapId<=910000017)return 150;if(server.maps.fmboss.ForgeFmBossSpawnerService.isBossRoom(mapId))return 200;return 0;}
 public static long hp(int mapId,long nativeHp){return switch(tier(mapId)){case 75->Math.max(100_000_000L,nativeHp*10L);case 150->Math.max(1_000_000_000L,nativeHp*100L);case 200->Math.max(10_000_000_000L,nativeHp*25L);default->nativeHp;};}
 public static int damageMultiplier(int mapId){return switch(tier(mapId)){case 75->2;case 150->4;case 200->6;default->1;};}
 public static void apply(int mapId,Monster monster){long target=hp(mapId,monster.getMaxHpLong());if(target>monster.getMaxHpLong()&&!monster.setForgePqMaxHp(target))throw new IllegalStateException("Cannot apply area HP to "+monster.getId());var stats=monster.getStats();stats.setExp(ForgeFirstRebirthBalance.experience(mapId,monster.getId(),stats.getExp()));stats.setPADamage(saturate((long)stats.getPADamage()*damageMultiplier(mapId)));stats.setMADamage(saturate((long)stats.getMADamage()*damageMultiplier(mapId)));}
 private static int saturate(long value){return (int)Math.max(0,Math.min(Integer.MAX_VALUE,value));}
 /** v83 reports damage computed from native WZ attack stats; scale before normal server mitigation. */
 public static int incoming(int mapId,Monster attacker,int damage){if(damage<=0||attacker==null||(!attacker.isForgeTrainingMob()&&!server.maps.fmboss.ForgeFmBossSpawnerService.isBossRoom(mapId)))return damage;return saturate((long)damage*damageMultiplier(mapId));}
}
