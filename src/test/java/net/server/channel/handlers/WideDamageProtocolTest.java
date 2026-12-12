package net.server.channel.handlers;

import client.Character;
import client.Client;
import client.Job;
import io.netty.buffer.Unpooled;
import net.packet.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import server.maps.MapleMap;
import tools.PacketCreator;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WideDamageProtocolTest {
    private static final long WIDE=3_200_000_000L;
    private static final class Parser extends AbstractDealDamageHandler {
        public void handlePacket(InPacket p,Client c) {}
        AttackInfo parse(InPacket p,Character chr,boolean ranged,boolean magic) {return parseDamage(p,chr,ranged,magic);}
    }
    private Character player(Job job) {
        Character chr=mock(Character.class);when(chr.getId()).thenReturn(1234);when(chr.getJob()).thenReturn(job);
        when(chr.getMap()).thenReturn(mock(MapleMap.class));when(chr.calculateMaxBaseDamage(anyInt())).thenReturn((long)Integer.MAX_VALUE);
        when(chr.getAllBuffs()).thenReturn(List.of());return chr;
    }
    private byte[] attack(boolean ranged,boolean magic,boolean wide) {
        OutPacket p=new ByteBufOutPacket();p.writeShort(magic?0x2e:ranged?0x2d:0x2c);
        p.writeByte(0);p.writeByte(0x12);p.writeInt(0);p.skip(8);p.writeByte(0);p.writeByte(0);p.writeByte(0);
        if(ranged) {p.writeByte(0);p.writeByte(4);p.writeByte(0);p.writeByte(0);p.skip(7);}
        else {p.writeByte(0);p.writeByte(4);p.skip(4);}
        p.writeInt(99);p.skip(4);p.skip(8);p.writeShort(0);
        List<WideDamageProtocol.Entry> entries=new ArrayList<>();
        for(var line:List.of(new WideDamageProtocol.Line(wide?WIDE:123456,true),new WideDamageProtocol.Line(wide?WIDE:400000,false))) {
            entries.add(new WideDamageProtocol.Entry(p.getBytes().length,line));p.writeInt(line.legacy());
        }
        p.skip(4);if(wide)WideDamageProtocol.append(p,entries);return p.getBytes();
    }
    @ParameterizedTest @EnumSource(Job.class)
    void actualParserAndAllObserverPathsPreserveWideCriticalHitsForEveryJob(Job job) {
        Character chr=player(job);
        for(int path=0;path<3;path++) {
            boolean ranged=path==1,magic=path==2;
            InPacket p=new ByteBufInPacket(Unpooled.wrappedBuffer(attack(ranged,magic,true)));p.seek(2);
            var parsed=new Parser().parse(p,chr,ranged,magic);
            var target=parsed.targets.get(99);
            assertEquals(WIDE*2,target.totalDamage());assertTrue(target.wideLines().getFirst().critical());
            assertFalse(target.wideLines().get(1).critical());
            var packet=switch(path) {
                case 0 -> PacketCreator.closeRangeAttack(chr,0,0,0,0x12,parsed.targets,4,0,0);
                case 1 -> PacketCreator.rangedAttack(chr,0,0,0,0x12,0,parsed.targets,4,0,0);
                default -> PacketCreator.magicAttack(chr,0,0,0,0x12,parsed.targets,777,4,0,0);
            };
            var trailer=WideDamageProtocol.decode(packet.getBytes());assertTrue(trailer.present());
            // The observer's first line begins after the common header and target ID/marker.
            var raw=java.nio.ByteBuffer.wrap(packet.getBytes()).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            int offset=2+4+1+1+1+1+1+1+1+1+4+4+1;
            var first=trailer.take(offset,raw.getInt(offset));assertEquals(WIDE,first.damage());assertTrue(first.critical());
            var second=trailer.take(offset+4,raw.getInt(offset+4));assertEquals(WIDE,second.damage());assertFalse(second.critical());
            trailer.requireConsumed();
        }
    }
    @Test void stockCriticalSignBitDecodesExactlyAndIsNotGuessedTwice() {
        var p=new ByteBufInPacket(Unpooled.wrappedBuffer(attack(false,false,false)));p.seek(2);
        var parsed=new Parser().parse(p,player(Job.BEGINNER),false,false);
        assertEquals(123456,parsed.targets.get(99).wideLines().getFirst().damage());
        assertTrue(parsed.targets.get(99).wideLines().getFirst().critical());
        assertEquals(0,PlayerDamage.decodeHitDamage(Integer.MIN_VALUE));
        assertEquals(Integer.MAX_VALUE,PlayerDamage.decodeHitDamage(-1));
    }
    @Test void longTotalsDoNotWrapAndImmunityAndIntentionalSkillRulesRemainEffective() {
        var target=new AbstractDealDamageHandler.AttackTarget((short)0,List.of(1,1),List.of(new WideDamageProtocol.Line(WIDE,true),new WideDamageProtocol.Line(WIDE,false)));
        assertEquals(6_400_000_000L,target.totalDamage());assertEquals(2,target.appliedTotal(true,Long.MAX_VALUE));
        assertEquals(200,target.appliedTotal(false,100));assertEquals(Long.MAX_VALUE,WideDamageProtocol.add(Long.MAX_VALUE,1));
    }
    @Test void malformedTrailersAndProxyMismatchAreRejected() {
        byte[] valid=attack(false,false,true);
        byte[] negative=valid.clone();int start=valid.length-8-(12+22);negative[start+12+2+7]=(byte)0x80;
        assertThrows(IllegalArgumentException.class,()->WideDamageProtocol.decode(negative));
        byte[] oversized=valid.clone();oversized[valid.length-8]=0;
        assertThrows(IllegalArgumentException.class,()->WideDamageProtocol.decode(oversized));
        var decoded=WideDamageProtocol.decode(valid);
        assertThrows(IllegalArgumentException.class,()->decoded.take(0,0));
    }
    @Test void realMapDamageBoundaryAndMonsterHpAcceptHitsAboveSignedInt() {
        MapleMap map=mock(MapleMap.class,org.mockito.Answers.CALLS_REAL_METHODS);
        server.life.Monster monster=mock(server.life.Monster.class);
        when(monster.getId()).thenReturn(100100);when(monster.isAlive()).thenReturn(true);
        when(monster.getStats()).thenReturn(new server.life.MonsterStats());
        Character chr=player(Job.BEGINNER);
        assertTrue(map.damageMonster(chr,monster,WIDE,(short)0));
        verify(monster).damage(chr,WIDE,false);
        var stats=new server.life.MonsterStats();stats.setHp(1_500_000_000);stats.setMp(1);
        var real=new server.life.Monster(9999999,stats);
        assertEquals(1_500_000_000,real.applyAndGetHpDamage(WIDE,false));assertEquals(0,real.getHp());
    }
    @Test void nativeWriterFixtureIsDecodedByTheJavaServer() throws Exception {
        try(var input=getClass().getResourceAsStream("/wide-damage-native-v1.bin")) {
            assertNotNull(input);byte[] bytes=input.readAllBytes();var decoded=WideDamageProtocol.decode(bytes);
            var b=java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            long[] expected={0,1,WIDE,10_000_000_000L,Long.MAX_VALUE};
            for(int i=0;i<expected.length;i++) {
                var line=decoded.take(2+4*i,b.getInt(2+4*i));assertEquals(expected[i],line.damage());assertTrue(line.critical());
            }
            decoded.requireConsumed();
        }
    }
    @Test void summonObserversCarryWideHitsAndFormulaChecksUseLong() throws Exception {
        var chr=player(Job.BEGINNER);
        var targets=List.of(new SummonDamageHandler.SummonAttackTarget(99,WIDE,(short)0));
        byte[] bytes=PacketCreator.summonAttack(chr.getId(),123,(byte)0,targets).getBytes();
        var wide=WideDamageProtocol.decode(bytes);
        int offset=2+4+4+1+1+1+4+1;
        var b=java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        var line=wide.take(offset,b.getInt(offset));assertEquals(WIDE,line.damage());assertFalse(line.critical());wide.requireConsumed();
        var effect=mock(server.StatEffect.class);when(effect.getMatk()).thenReturn((short)1000);
        when(chr.getTotalMagic()).thenReturn(10000);when(chr.calculateMaxBaseMagicDamage(10000)).thenReturn(100_000_000L);
        assertEquals(5_000_000_000L,SummonDamageHandler.calcMaxDamage(effect,chr,true));
        String path=System.getProperty("forgems.wide.fixture.output");
        if(path!=null) java.nio.file.Files.write(java.nio.file.Path.of(path),PacketCreator.closeRangeAttack(chr,0,0,0,0x12,
                Map.of(99,new AbstractDealDamageHandler.AttackTarget((short)0,List.of(1,1),List.of(new WideDamageProtocol.Line(WIDE,true),new WideDamageProtocol.Line(400000,false)))),4,0,0).getBytes());
    }
    @Test void mesoExplosionUsesWideValuesThroughItsSeparateParser() {
        Character chr=player(Job.CHIEFBANDIT);int skill=constants.skills.ChiefBandit.MESO_EXPLOSION;
        when(chr.getSkillLevel(skill)).thenReturn(1);
        OutPacket out=new ByteBufOutPacket();out.writeShort(0x2c);out.writeByte(0);out.writeByte(0x10);out.writeInt(skill);
        out.skip(8);out.writeByte(0);out.writeByte(0);out.writeByte(0);out.skip(6);
        out.writeInt(99);out.skip(4);out.skip(8);out.writeByte(2);
        List<WideDamageProtocol.Entry> entries=new ArrayList<>();
        for(int i=0;i<2;i++) {var line=new WideDamageProtocol.Line(WIDE,false);entries.add(new WideDamageProtocol.Entry(out.getBytes().length,line));out.writeInt(line.legacy());}
        out.skip(4);out.skip(4);out.writeByte(0);out.writeShort(123);WideDamageProtocol.append(out,entries);
        var in=new ByteBufInPacket(Unpooled.wrappedBuffer(out.getBytes()));in.seek(2);
        var parsed=new Parser().parse(in,chr,false,false);
        assertEquals(6_400_000_000L,parsed.targets.get(99).totalDamage());assertEquals(123,parsed.targets.get(99).delay());
        var packet=PacketCreator.closeRangeAttack(chr,skill,1,0,0x10,parsed.targets,4,0,0);
        var wide=WideDamageProtocol.decode(packet.getBytes());assertTrue(wide.present());
    }
    @Test void standaloneSkillPacketsAreWideButMonsterHealingKeepsItsSignedPayload() {
        var bytes=PacketCreator.damageMonster(99,WIDE).getBytes();
        var wide=WideDamageProtocol.decode(bytes);
        var b=java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        assertEquals(WIDE,wide.take(7,b.getInt(7)).damage());wide.requireConsumed();
        var heal=PacketCreator.healMonster(99,123,100,1000).getBytes();
        assertFalse(WideDamageProtocol.decode(heal).present());
        assertEquals(-123,java.nio.ByteBuffer.wrap(heal).order(java.nio.ByteOrder.LITTLE_ENDIAN).getInt(7));
    }
}
