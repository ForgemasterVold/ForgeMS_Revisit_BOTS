package server.skills;
import client.Skill;
import client.SkillFactory;
import org.junit.jupiter.api.Test;
import java.util.*;
import tools.DatabaseConnection;
import static org.junit.jupiter.api.Assertions.*;
class CygnusFinalSkillsTest {
 @Test void everyFinalAliasIsUniqueAndUsesTheCorrectGmsCapstoneAtTheFinalJobOnly(){
  assertTrue(DatabaseConnection.initializeConnectionPool());SkillFactory.loadAllSkills();Set<Integer> ids=new HashSet<>();
  for(int original:new int[]{11111004,11110005,12111003,12111004,13111002,13110003,14111005,14110004,15111004,15111005}){
   int id=original+10000,job=id/10000;assertTrue(ids.add(id));assertEquals(original,CygnusFinalSkills.canonical(id));Skill alias=SkillFactory.getSkill(id),source=SkillFactory.getSkill(original);assertNotNull(alias);assertEquals(source.getMaxLevel(),alias.getMaxLevel());assertTrue(ForgeMaxSkillService.isEligible(alias,job));assertFalse(ForgeMaxSkillService.isEligible(alias,job-1));
   for(int level=1;level<=source.getMaxLevel();level++){var a=alias.getEffect(level);var b=source.getEffect(level);assertEquals(b.getDamage(),a.getDamage());assertEquals(b.getAttackCount(),a.getAttackCount());assertEquals(b.getDuration(),a.getDuration());}
  }
  for(int id:new int[]{0,4111006,14101004,21120005,1311001})assertEquals(id,CygnusFinalSkills.canonical(id));
 }
}
