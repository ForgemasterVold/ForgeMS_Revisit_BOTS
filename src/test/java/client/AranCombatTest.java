package client;
import constants.skills.Aran;
import org.junit.jupiter.api.Test;
import net.server.Server;
import net.server.channel.handlers.AranComboHandler;
import net.packet.InPacket;
import server.StatEffect;
import tools.PacketCreator;
import java.lang.reflect.Field;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AranCombatTest {
 void field(Character p,String name,Object value)throws Exception {Field f=Character.class.getDeclaredField(name);f.setAccessible(true);f.set(p,value);}
 Skill skill(int id,int max){Skill s=mock(Skill.class);when(s.getId()).thenReturn(id);when(s.getMaxLevel()).thenReturn(max);return s;}
 @Test void passiveGrantsAndOldSavesDriveAllHiddenSwingStagesWithoutGrantingUnlearnedPassives()throws Exception {
  Character p=mock(Character.class,CALLS_REAL_METHODS);field(p,"skills",new java.util.concurrent.ConcurrentHashMap<Skill,Character.SkillEntry>());doNothing().when(p).sendPacket(any());
  Map<Integer,Skill> skills=new HashMap<>();for(int id:new int[]{Aran.FULL_SWING,Aran.HIDDEN_FULL_DOUBLE,Aran.HIDDEN_FULL_TRIPLE,Aran.OVER_SWING,Aran.HIDDEN_OVER_DOUBLE,Aran.HIDDEN_OVER_TRIPLE})skills.put(id,skill(id,id/10000==2111?20:30));
  try(var factory=mockStatic(SkillFactory.class)){
   factory.when(()->SkillFactory.getSkill(anyInt())).thenAnswer(i->skills.get(i.getArgument(0)));
   p.changeSkillLevel(skills.get(Aran.FULL_SWING),(byte)20,20,-1);p.changeSkillLevel(skills.get(Aran.OVER_SWING),(byte)30,30,-1);
   for(int id:new int[]{Aran.HIDDEN_FULL_DOUBLE,Aran.HIDDEN_FULL_TRIPLE,Aran.HIDDEN_OVER_DOUBLE,Aran.HIDDEN_OVER_TRIPLE}){int expected=id/10000==2111?20:30;assertEquals(expected,p.getSkillLevel(id));assertEquals(expected,p.getSkillLevel(skills.get(id)));assertEquals(expected,p.getSkills().get(skills.get(id)).skillevel);}
   @SuppressWarnings("unchecked") Map<Skill,Character.SkillEntry> mutable=(Map<Skill,Character.SkillEntry>)getSkillsField(p);mutable.remove(skills.get(Aran.HIDDEN_FULL_DOUBLE));assertEquals(20,p.getSkillLevel(Aran.HIDDEN_FULL_DOUBLE));p.ensureAranSwingSkills();assertEquals(20,mutable.get(skills.get(Aran.HIDDEN_FULL_DOUBLE)).skillevel);
   mutable.remove(skills.get(Aran.FULL_SWING));p.ensureAranSwingSkills();assertEquals(0,p.getSkillLevel(Aran.HIDDEN_FULL_DOUBLE));assertFalse(mutable.containsKey(skills.get(Aran.HIDDEN_FULL_TRIPLE)));
  }
 }
 Object getSkillsField(Character p)throws Exception{Field f=Character.class.getDeclaredField("skills");f.setAccessible(true);return f.get(p);}
 @Test void resetAndNegativeComboCountsClearTheNativeCounter()throws Exception {
  Character p=mock(Character.class);doCallRealMethod().when(p).setCombo(anyShort());field(p,"combocounter",(short)100);
  try(var packets=mockStatic(PacketCreator.class)){
   p.setCombo((short)0);packets.verify(()->PacketCreator.showCombo((short)0));verify(p).cancelEffectFromBuffStat(BuffStat.ARAN_COMBO);
   p.setCombo((short)-1);assertEquals((short)0,getComboField(p));
  }
 }
 short getComboField(Character p)throws Exception{Field f=Character.class.getDeclaredField("combocounter");f.setAccessible(true);return f.getShort(p);}
 @Test void comboThresholdsTimeoutAndMaximumDoNotWrapOrBuffNonAranPlayers() {
  Character p=mock(Character.class);Client c=mock(Client.class);when(c.getPlayer()).thenReturn(p);when(p.getJob()).thenReturn(Job.ARAN3);Skill ability=skill(Aran.COMBO_ABILITY,10);when(p.getSkillLevel(ability)).thenReturn((byte)10);Server server=mock(Server.class);when(server.getCurrentTime()).thenReturn(10000L);StatEffect effect=mock(StatEffect.class);when(ability.getEffect(1)).thenReturn(effect);when(p.getCombo()).thenReturn((short)9);when(p.getLastCombo()).thenReturn(9000L);
  try(var factory=mockStatic(SkillFactory.class);var servers=mockStatic(Server.class)){
   factory.when(()->SkillFactory.getSkill(Aran.COMBO_ABILITY)).thenReturn(ability);servers.when(Server::getInstance).thenReturn(server);
   new AranComboHandler().handlePacket(mock(InPacket.class),c);verify(effect).applyComboBuff(p,10);verify(p).setCombo((short)10);
   when(p.getLastCombo()).thenReturn(1000L);new AranComboHandler().handlePacket(mock(InPacket.class),c);verify(p).setCombo((short)1);
   when(p.getJob()).thenReturn(Job.HERO);clearInvocations(p);new AranComboHandler().handlePacket(mock(InPacket.class),c);verify(p,never()).setCombo(anyShort());
  }
 }
}
