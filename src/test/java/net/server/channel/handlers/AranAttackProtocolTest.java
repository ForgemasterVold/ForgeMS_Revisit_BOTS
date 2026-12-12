package net.server.channel.handlers;
import client.*;
import client.Character;
import constants.skills.Aran;
import io.netty.buffer.Unpooled;
import net.packet.*;
import org.junit.jupiter.api.Test;
import server.maps.MapleMap;
import server.skills.CygnusFinalSkills;
import tools.DatabaseConnection;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AranAttackProtocolTest {
 static class Parser extends AbstractDealDamageHandler {public void handlePacket(InPacket p,Client c){}AttackInfo read(InPacket p,Character c,boolean ranged){return parseDamage(p,c,ranged,false);}}
 @Test void allAranAttackStagesAndFinishersParseMultipleTargetsWithWideCriticalDamage(){
  assertTrue(DatabaseConnection.initializeConnectionPool());SkillFactory.loadAllSkills();Character chr=mock(Character.class);when(chr.getJob()).thenReturn(Job.ARAN4);when(chr.getMap()).thenReturn(mock(MapleMap.class));when(chr.getAllBuffs()).thenReturn(List.of());when(chr.calculateMaxBaseDamage(anyInt())).thenReturn(10_000_000_000L);
  when(chr.getSkillLevel(anyInt())).thenAnswer(i->{var skill=SkillFactory.getSkill((int)i.getArgument(0));return skill==null?0:skill.getMaxLevel();});when(chr.getSkillLevel(any(Skill.class))).thenAnswer(i->(byte)((Skill)i.getArgument(0)).getMaxLevel());
  for(int id:new int[]{Aran.DOUBLE_SWING,Aran.TRIPLE_SWING,Aran.HIDDEN_FULL_DOUBLE,Aran.HIDDEN_FULL_TRIPLE,Aran.HIDDEN_OVER_DOUBLE,Aran.HIDDEN_OVER_TRIPLE,Aran.FINAL_CHARGE,Aran.FINAL_TOSS,Aran.ROLLING_SPIN,Aran.FINAL_BLOW,Aran.COMBO_SMASH,Aran.COMBO_FENRIR,Aran.COMBO_TEMPEST,1311001,11121004}){
   int canonical=CygnusFinalSkills.canonical(id);Skill skill=SkillFactory.getSkill(canonical);assertNotNull(skill);int hits=Math.max(1,skill.getEffect(skill.getMaxLevel()).getAttackCount());boolean ranged=id==Aran.COMBO_SMASH||id==Aran.COMBO_FENRIR||id==Aran.COMBO_TEMPEST;
   OutPacket packet=new ByteBufOutPacket();packet.writeShort(ranged?0x2d:0x2c);packet.writeByte(0);packet.writeByte((2<<4)|hits);packet.writeInt(id);packet.skip(8);packet.writeByte(0);packet.writeByte(0);packet.writeByte(0);
   if(ranged){packet.writeByte(0);packet.writeByte(4);packet.writeByte(0);packet.writeByte(0);packet.skip(7);}else{packet.writeByte(0);packet.writeByte(4);packet.skip(4);}
   List<WideDamageProtocol.Entry> wide=new ArrayList<>();for(int target=0;target<2;target++){packet.writeInt(99+target);packet.skip(4);packet.skip(8);packet.writeShort(0);for(int hit=0;hit<hits;hit++){var line=new WideDamageProtocol.Line(3_200_000_000L,hit%2==0);wide.add(new WideDamageProtocol.Entry(packet.getBytes().length,line));packet.writeInt(line.legacy());}packet.skip(4);}WideDamageProtocol.append(packet,wide);
   InPacket input=new ByteBufInPacket(Unpooled.wrappedBuffer(packet.getBytes()));input.seek(2);var result=new Parser().read(input,chr,ranged);assertEquals(canonical,result.skill);assertEquals(2,result.targets.size());for(var target:result.targets.values()){assertEquals(3_200_000_000L*hits,target.totalDamage());assertEquals(hits,target.wideLines().size());assertTrue(target.wideLines().getFirst().critical());}
  }
 }
}
