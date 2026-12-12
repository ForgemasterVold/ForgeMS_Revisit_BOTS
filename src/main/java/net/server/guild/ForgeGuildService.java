package net.server.guild;

import client.Character;
import config.YamlConfig;
import constants.string.CharsetConstants;
import net.server.Server;

/** Solo guild services. Fees are reserved atomically and refunded on persistence failure. */
public final class ForgeGuildService {
    private ForgeGuildService() {}
    public static int creationFee() { return Math.max(1,YamlConfig.config.server.CREATE_GUILD_COST); }
    public static String normalizeName(String input) {
        if(input==null)return null;
        String name=input.strip();
        if(name.isEmpty() || !CharsetConstants.CHARSET.newEncoder().canEncode(name)
                || name.getBytes(CharsetConstants.CHARSET).length>12)return null;
        if(name.codePoints().anyMatch(c->c=='#' || java.lang.Character.isISOControl(c)
                || java.lang.Character.getType(c)==java.lang.Character.FORMAT))return null;
        return name;
    }
    public static String create(Character player,String input) {
        String name=normalizeName(input);
        if(name==null)return "Use a name of 1-12 client-supported bytes. Letters, numbers, spaces and punctuation are welcome; control characters and # are not supported.";
        synchronized(player) {
            if(player.getGuildId()>0)return "Leave your current guild before creating another one.";
            int cost=creationFee();
            if(!player.trySpendMeso(cost))return "You need "+cost+" mesos to create a guild.";
            int id;
            try {id=Server.getInstance().createGuild(player.getId(),name);}
            catch(RuntimeException ex) {player.gainMeso(cost,true,false,true);throw ex;}
            if(id<=0) {
                player.gainMeso(cost,true,false,true);
                return "That name is already in use, or the guild could not be saved. Your mesos were refunded; please try another name.";
            }
            GuildCharacter membership=player.getMGC();
            membership.setGuildId(id);membership.setGuildRank(1);membership.setAllianceRank(5);
            Guild guild=Server.getInstance().getGuild(id,player.getWorld(),player);
            if(guild!=null) {
                player.sendPacket(GuildPackets.showGuildInfo(player));
                guild.broadcastNameChanged();guild.broadcastEmblemChanged();
            }
            return "Your guild '"+name+"' has been created! Emblems and borders are free. Speak with me to buy more member slots.";
        }
    }
    public static String expand(Character player) {
        synchronized(player) {
            Guild guild=player.getGuild();
            if(player.getGuildId()<=0 || player.getGuildRank()!=1 || guild==null)return "Only the guild leader can buy more member slots.";
            synchronized(guild) {
                if(guild.getCapacity()>=100)return "Your guild already has the maximum of 100 member slots.";
                int cost=Math.max(1,Guild.getIncreaseGuildCost(guild.getCapacity()));
                if(!player.trySpendMeso(cost))return "You need "+cost+" mesos to increase guild capacity.";
                if(!Server.getInstance().increaseGuildCapacity(player.getGuildId())) {
                    player.gainMeso(cost,true,false,true);
                    return "The capacity upgrade could not be saved. Your mesos were refunded.";
                }
                return "Your guild now has "+guild.getCapacity()+" member slots.";
            }
        }
    }
}
