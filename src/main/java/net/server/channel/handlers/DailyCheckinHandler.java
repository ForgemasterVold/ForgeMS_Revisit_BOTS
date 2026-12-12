package net.server.channel.handlers;
import client.Client;import net.AbstractPacketHandler;import net.packet.InPacket;import server.DailyCheckinService;
public final class DailyCheckinHandler extends AbstractPacketHandler {
 @Override public void handlePacket(InPacket p,Client c){if(c.getPlayer()==null||p.available()<1)return;int action=p.readUnsignedByte();if(action==2&&p.available()==0){if(c.markDailyCheckinReady())DailyCheckinService.open(c,true);}else if(action==0&&p.available()==0){c.markDailyCheckinReady();DailyCheckinService.open(c,false);}else if(action==1&&p.available()==1){DailyCheckinService.claim(c,p.readUnsignedByte());}}
}
