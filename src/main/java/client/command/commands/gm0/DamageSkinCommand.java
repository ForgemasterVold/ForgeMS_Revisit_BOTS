package client.command.commands.gm0;
import client.Client;import client.command.Command;import server.ForgeDamageSkinService;
public final class DamageSkinCommand extends Command {
 {setDescription("List your damage skins or select one: @damageskin [id]. ID 0 restores default.");}
 @Override public void execute(Client c,String[] args){try{if(args.length==0){c.getPlayer().dropMessage(5,"Owned damage skins: 0 (default), "+ForgeDamageSkinService.owned(c.getPlayer().getId())+". Use @damageskin <id> to equip.");return;}if(args.length!=1)throw new IllegalArgumentException();int id=Integer.parseInt(args[0]);c.getPlayer().dropMessage(5,ForgeDamageSkinService.apply(c.getPlayer(),id)?"Damage skin "+id+" equipped.":"You do not own that skin.");}catch(NumberFormatException e){c.getPlayer().dropMessage(5,"Use @damageskin <numeric skin ID>.");}catch(Exception e){c.getPlayer().dropMessage(5,"Unable to change damage skin.");org.slf4j.LoggerFactory.getLogger(getClass()).error("Damage skin selection failed",e);}}
}
