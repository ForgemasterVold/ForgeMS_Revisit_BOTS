package server;
import client.*;
import client.Character;
import constants.skills.Aran;
import constants.skills.NightWalker;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import server.maps.MapleMap;
import tools.DatabaseConnection;
import java.awt.Point;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AranBuffAndSkillsTest {
 @BeforeAll static void loadRealSkills(){assertTrue(DatabaseConnection.initializeConnectionPool());SkillFactory.loadAllSkills();}
 Character actor(int combo){Character p=mock(Character.class);when(p.getCombo()).thenReturn((short)combo);when(p.getJob()).thenReturn(Job.ARAN4);when(p.getLevel()).thenReturn(200);when(p.isAlive()).thenReturn(true);when(p.getPosition()).thenReturn(new Point());when(p.getMap()).thenReturn(mock(MapleMap.class));Client c=mock(Client.class);when(c.getPlayer()).thenReturn(p);when(p.getClient()).thenReturn(c);when(p.applyHpMpChange(anyInt(),anyInt(),anyInt())).thenReturn(true);return p;}
 @Test void everyCanonicalAranSkillAndGmsCygnusCapstoneLoadsWithValidEffects()throws Exception {
  for(var field:Aran.class.getDeclaredFields())if(field.getType()==int.class){int id=field.getInt(null);var skill=SkillFactory.getSkill(id);assertNotNull(skill,"Missing Aran skill "+id);assertTrue(skill.getMaxLevel()>0);for(int level=1;level<=skill.getMaxLevel();level++)assertNotNull(skill.getEffect(level));}
  for(int id:new int[]{11111004,11110005,12111003,12111004,13111002,13110003,14111005,14110004,15111004,15111005}){var skill=SkillFactory.getSkill(id);assertNotNull(skill,"Missing GMS capstone "+id);assertNotNull(skill.getEffect(skill.getMaxLevel()));}
  assertEquals(14111005,NightWalker.TRIPLE_THROW);
  for(int level=1;level<=30;level++)assertEquals(3,SkillFactory.getSkill(1311001).getEffect(level).getAttackCount());
 }
 @Test void insufficientComboCannotCastDrainOrBarrierOrSpendMp(){for(int id:new int[]{Aran.COMBO_DRAIN,Aran.COMBO_BARRIER}){Character p=actor(Aran.comboRequired(id)-1);assertFalse(SkillFactory.getSkill(id).getEffect(1).applyTo(p));verify(p,never()).applyHpMpChange(anyInt(),anyInt(),anyInt());verify(p,never()).setCombo(anyShort());}}
 @Test void failedResourcePaymentPreservesCombos(){for(int id:new int[]{Aran.COMBO_DRAIN,Aran.COMBO_BARRIER}){Character p=actor(Aran.comboRequired(id));when(p.applyHpMpChange(anyInt(),anyInt(),anyInt())).thenReturn(false);assertFalse(SkillFactory.getSkill(id).getEffect(1).applyTo(p));verify(p,never()).setCombo(anyShort());}}
 @Test void successfulOriginatingBuffSpendsComboAndPartyRecipientKeepsTheirs(){
  for(int id:new int[]{Aran.COMBO_DRAIN,Aran.COMBO_BARRIER}){Character caster=actor(Aran.comboRequired(id)),recipient=actor(75);StatEffect effect=SkillFactory.getSkill(id).getEffect(1);assertTrue(effect.applyTo(caster));verify(caster).setCombo((short)0);assertTrue(effect.applyToTarget(caster,recipient));verify(recipient,never()).setCombo(anyShort());}
 }
}
