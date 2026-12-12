package net.server.channel.handlers;

import net.packet.InPacket;
import net.packet.OutPacket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;

/** Versioned, bounded trailer. Legacy attack bytes and their positions remain intact. */
public final class WideDamageProtocol {
    public static final int MAGIC = 0x314D4446; // FDM1
    public static final int MAX_LINES = 225;
    public static final int LEGACY_PROXY_MAX = 0x5fffffff;
    public record Line(long damage, boolean critical) {
        public Line { if (damage < 0) throw new IllegalArgumentException("Negative hit magnitude"); }
        public int legacy() {
            int proxy=(int)Math.min(damage,LEGACY_PROXY_MAX);
            return critical ? proxy | Integer.MIN_VALUE : proxy;
        }
    }
    public record Entry(int offset, Line line) {}
    private final Map<Integer,Line> remaining;
    private final boolean present;
    private WideDamageProtocol(Map<Integer,Line> lines, boolean present) {this.remaining=lines;this.present=present;}
    public boolean present() {return present;}
    public Line take(int offset, int legacy) {
        Line line=remaining.remove(offset);
        if (present && line==null) throw new IllegalArgumentException("Missing wide hit entry");
        if(line!=null && line.legacy()!=legacy) throw new IllegalArgumentException("Wide hit proxy mismatch");
        return line;
    }
    public void requireConsumed() {
        if(!remaining.isEmpty()) throw new IllegalArgumentException("Unmatched wide hit entries");
    }
    public static WideDamageProtocol read(InPacket packet) {
        int position=packet.getPosition(),length=position+packet.available();
        try {packet.seek(0);return decode(packet.readBytes(length));}
        finally {packet.seek(position);}
    }
    public static WideDamageProtocol decode(byte[] bytes) {
        Map<Integer,Line> entries=new HashMap<>();
        if(bytes.length<20) return new WideDamageProtocol(entries,false);
        ByteBuffer b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if(b.getInt(bytes.length-4)!=MAGIC) return new WideDamageProtocol(entries,false);
        int size=b.getInt(bytes.length-8),start=bytes.length-8-size;
        if(size<12 || size>12+MAX_LINES*11 || start<2) throw new IllegalArgumentException("Invalid wide trailer length");
        b.position(start);
        if(b.getInt()!=MAGIC || b.getShort()!=1) throw new IllegalArgumentException("Unsupported wide trailer");
        int count=Short.toUnsignedInt(b.getShort());
        if(count<1 || count>MAX_LINES || size!=12+11*count || b.getInt()!=start) throw new IllegalArgumentException("Invalid wide trailer layout");
        for(int i=0;i<count;i++) {
            int offset=Short.toUnsignedInt(b.getShort());long damage=b.getLong();int flags=Byte.toUnsignedInt(b.get());
            if(offset<2 || offset+4>start || flags>1 || damage<0 || entries.put(offset,new Line(damage,flags==1))!=null)
                throw new IllegalArgumentException("Invalid wide damage entry");
        }
        return new WideDamageProtocol(entries,true);
    }
    public static void append(OutPacket packet,List<Entry> entries) {
        if(entries.isEmpty()) return;
        if(entries.size()>MAX_LINES) throw new IllegalArgumentException("Too many wide attack lines");
        int length=packet.getBytes().length;
        packet.writeInt(MAGIC);packet.writeShort(1);packet.writeShort(entries.size());packet.writeInt(length);
        for(Entry entry:entries) {
            if(entry.offset<2 || entry.offset+4>length || entry.offset>65535) throw new IllegalArgumentException("Bad hit offset");
            packet.writeShort(entry.offset);packet.writeLong(entry.line.damage);packet.writeByte(entry.line.critical?1:0);
        }
        packet.writeInt(12+entries.size()*11);packet.writeInt(MAGIC);
    }
    public static long add(long a,long b) {
        if(a<0 || b<0) throw new IllegalArgumentException("Negative damage sum");
        return a>Long.MAX_VALUE-b ? Long.MAX_VALUE : a+b;
    }
}
