package server.pq;

import client.Character;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.life.Monster;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/** Instance-only health budget. Damage, rewards, EXP and outside-world monsters are unchanged. */
public final class ForgePqBalance {
 private static final Logger log=LoggerFactory.getLogger(ForgePqBalance.class);
 private static final Set<Integer> MECHANIC_MOBS=Set.of(9300173,9300174,9300175);
 public record Settings(boolean enabled,long mobUnits,long bossUnits) {
  public Settings {if(mobUnits<1||mobUnits>100000||bossUnits<1||bossUnits>1000000)throw new IllegalArgumentException("Invalid PQ health units");}
 }
 public record Profile(long partyBaseDamage,int players,Settings settings) {
  public Profile {if(partyBaseDamage<1||players<1)throw new IllegalArgumentException("Empty PQ profile");}
  public long health(long original,boolean boss) {
   long units=boss?settings.bossUnits():settings.mobUnits();
   long target=partyBaseDamage>Long.MAX_VALUE/units?Long.MAX_VALUE:partyBaseDamage*units;
   return Math.max(original,target);
  }
 }
 private static final Settings SETTINGS=loadSettings();
 private ForgePqBalance() {}
 private static Settings loadSettings() {
  Path file=Path.of("config","forge-pq-balance.properties");Properties p=new Properties();
  if(Files.exists(file))try(var in=Files.newInputStream(file)){p.load(in);}catch(Exception e){throw new IllegalStateException("Cannot read "+file,e);}
  return new Settings(Boolean.parseBoolean(p.getProperty("enabled","true")),Long.parseLong(p.getProperty("mob.baseDamageUnits","24")),Long.parseLong(p.getProperty("boss.baseDamageUnits","1200")));
 }
 public static Profile snapshot(List<Character> players) {
  if(players.isEmpty()||!SETTINGS.enabled())return null;
  long total=0;
  for(Character player:players){
   long base=Math.max(1,Math.max(player.calculateMaxBaseDamage(player.getTotalWatk()),player.calculateMaxBaseMagicDamage(player.getTotalMagic())));
   // Current stats carry rebirth progression; no second rebirth multiplier double-counts it.
   total=Long.MAX_VALUE-total<base?Long.MAX_VALUE:total+base;
  }
  return new Profile(total,players.size(),SETTINGS);
 }
 public static boolean apply(Profile profile,Monster mob) {
  if(profile==null||!profile.settings().enabled()||mob.getStats().isFriendly()||mob.getStats().getHp()<=50||MECHANIC_MOBS.contains(mob.getId()))return false;
  return mob.setForgePqMaxHp(profile.health(mob.getMaxHpLong(),mob.isBoss()));
 }
 public static void describe(String event,Profile profile){if(profile!=null)log.info("Forge PQ {} health profile: {} players, base damage {}, mob units {}, boss units {}",event,profile.players(),profile.partyBaseDamage(),profile.settings().mobUnits(),profile.settings().bossUnits());}
}
