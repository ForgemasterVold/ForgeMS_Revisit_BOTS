package net.server.channel.handlers;
import client.Client;import net.AbstractPacketHandler;import net.packet.InPacket;import server.ForgeDamageSkinService;
public final class DamageSkinHandler extends AbstractPacketHandler {
 private final int action;public DamageSkinHandler(int action){this.action=action;}
 @Override public void handlePacket(InPacket p,Client c){if(c.getPlayer()==null)return;if((action==0&&p.available()!=0)||(action!=0&&p.available()!=4))return;try{ForgeDamageSkinService.handle(c,action,action==0?0:p.readInt());}catch(Exception e){org.slf4j.LoggerFactory.getLogger(getClass()).error("Damage skin request failed for character {}",c.getPlayer().getId(),e);c.getPlayer().dropMessage(5,"Damage skin service unavailable; try again shortly.");}}
}
