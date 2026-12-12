package client.command.commands.gm2;
import client.Client;
import client.command.Command;
import server.maps.MapleMap;
import server.maps.permanent.ForgePermanentSpawnDefinitions;

public final class ResetFmCommand extends Command {
    { setDescription("Immediately restore a training room's managed mob population: !resetfm [1-12]."); }
    @Override public void execute(Client client,String[] params) {
        var actor=client.getPlayer();if(actor.gmLevel()<2)return;
        if(params.length>1){actor.dropMessage(5,"Syntax: !resetfm [room 1-12]");return;}
        int mapId=actor.getMapId();
        if(params.length==1){try{int room=Integer.parseInt(params[0]);if(room<1||room>12)throw new NumberFormatException();mapId=910000000+room;}catch(NumberFormatException e){actor.dropMessage(5,"Choose training room 1-12.");return;}}
        if(ForgePermanentSpawnDefinitions.find(mapId).isEmpty()){actor.dropMessage(5,"Use this in FM1-12, or specify a room number.");return;}
        MapleMap map=client.getChannelServer().getMapFactory().getMap(mapId);
        int removed=map.resetForgeTrainingMobs();
        actor.dropMessage(6,"Reset FM"+(mapId-910000000)+" training mobs; removed "+removed+" managed mobs and restored the configured population.");
        StaffCommandSupport.audit(actor,"RESET_FM_TRAINING",null,"map="+mapId+" channel="+client.getChannel()+" removed="+removed);
    }
}
