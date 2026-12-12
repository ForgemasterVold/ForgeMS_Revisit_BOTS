package service;
import client.Character;
import client.Client;
import client.command.Command;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.server.Server;
import tools.PacketCreator;
import java.nio.file.*;
import java.util.*;

/** Owner-authored rules; no placeholder rule text is broadcast to players. */
public final class ForgeEventRulesService {
    private ForgeEventRulesService(){}
    public static Map<GmEventService.HostedEvent,List<String>> commands(){
        var map=new LinkedHashMap<GmEventService.HostedEvent,List<String>>();
        map.put(GmEventService.HostedEvent.HIDE_AND_SEEK,List.of("hide&seek","hideandseek"));
        map.put(GmEventService.HostedEvent.SCAVENGER_HUNT,List.of("scavengerhunt"));
        map.put(GmEventService.HostedEvent.TRIVIA,List.of("trivia"));
        map.put(GmEventService.HostedEvent.X_O,List.of("xo","x/o"));
        map.put(GmEventService.HostedEvent.SPLIT_DECISION,List.of("splitdecision"));
        map.put(GmEventService.HostedEvent.JUMP_QUEST_CHALLENGE,List.of("jqchallenge","jumpquestchallenge"));
        map.put(GmEventService.HostedEvent.LEVELS_MUSICAL_CHAIRS,List.of("musicalchairs","levels"));
        map.put(GmEventService.HostedEvent.SIMON_SAYS,List.of("simonsays"));
        map.put(GmEventService.HostedEvent.FASHION_SHOW,List.of("fashionshow"));
        map.put(GmEventService.HostedEvent.COMMUNITY_LOOT_RUSH,List.of("lootrush","communitylootrush"));
        map.put(GmEventService.HostedEvent.COMMUNITY_BOSS_HUNT,List.of("bosshunt","communitybosshunt"));return map;
    }
    public static final class RulesCommand extends Command {
        private final GmEventService.HostedEvent event;
        public RulesCommand(GmEventService.HostedEvent event){this.event=event;setRank(2);setDescription("Announce "+event.displayName()+" rules to the world as the invoking GM.");}
        @Override public void execute(Client c,String[] params){announce(c.getPlayer(),event);}
    }
    public static void announce(Character actor,GmEventService.HostedEvent event){
        if(actor==null||actor.gmLevel()<2||!actor.isLoggedinWorld())throw new IllegalArgumentException("Online Intern or higher required.");
        try{
            Map<String,List<String>> rules=new Gson().fromJson(Files.readString(Path.of("config/event-rules.json")),new TypeToken<Map<String,List<String>>>(){}.getType());
            var lines=rules==null?null:rules.get(event.name());
            if(lines==null||lines.isEmpty()){actor.dropMessage(5,"Rules for "+event.displayName()+" are awaiting the owner's wording in config/event-rules.json.");return;}
            if(lines.stream().anyMatch(x->x==null||x.isBlank()||x.length()>180||x.indexOf('\n')>=0||x.indexOf('\r')>=0))throw new IllegalArgumentException("Use nonempty rule lines of at most 180 characters.");
            for(String line:lines)Server.getInstance().broadcastMessage(actor.getWorld(),PacketCreator.serverNotice(6,"["+actor.getName()+"] "+event.displayName()+": "+line));
        }catch(java.io.IOException|com.google.gson.JsonParseException|IllegalArgumentException e){actor.dropMessage(5,"The event rules could not be loaded: "+e.getMessage());}
    }
}
