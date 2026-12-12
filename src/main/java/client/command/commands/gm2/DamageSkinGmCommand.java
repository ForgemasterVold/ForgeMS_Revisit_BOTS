package client.command.commands.gm2;
import client.Client;import client.command.Command;import server.ForgeDamageSkinService;
public final class DamageSkinGmCommand extends Command {
 {setDescription("Test a skin or grant a persistent event reward: !damageskin test <id> | grant <name> <id> | list.");}
 @Override public void execute(Client c,String[] args){var actor=c.getPlayer();try{
  if(args.length==1&&args[0].equals("list")){actor.dropMessage(5,"Valid skin IDs: "+ForgeDamageSkinService.catalog());return;}
  if(args.length==2&&args[0].equals("test")){int id=Integer.parseInt(args[1]);if(id!=0)ForgeDamageSkinService.grant(actor.getId(),id);ForgeDamageSkinService.apply(actor,id);StaffCommandSupport.audit(actor,"DAMAGE_SKIN_TEST",actor,"skin="+id);actor.dropMessage(5,"Skin "+id+" equipped. Attack a mob to test normal/critical hits; use !damageskin test 0 to restore default.");return;}
  if(args.length==3&&args[0].equals("grant")){int id=Integer.parseInt(args[2]);var profile=StaffCommandSupport.findProfile(args[1]);if(profile==null){actor.dropMessage(5,"Character not found.");return;}boolean added=ForgeDamageSkinService.grant(profile.characterId(),id);var target=StaffCommandSupport.findOnlineCharacter(args[1]);if(target!=null){ForgeDamageSkinService.sync(target.getClient());target.dropMessage(5,"You received damage skin "+id+" as an event reward! Equip it with @damageskin "+id+".");}StaffCommandSupport.audit(actor,"DAMAGE_SKIN_EVENT_REWARD",target,"characterId="+profile.characterId()+" skin="+id+" newlyGranted="+added);actor.dropMessage(5,added?"Granted skin "+id+" to "+profile.name()+" permanently.":"That character already owns skin "+id+".");return;}
  actor.dropMessage(5,"Use !damageskin test <id>, !damageskin grant <name> <id>, or !damageskin list.");
 }catch(IllegalArgumentException e){actor.dropMessage(5,"Use a valid numeric skin ID from !damageskin list.");}catch(Exception e){org.slf4j.LoggerFactory.getLogger(getClass()).error("Damage skin GM command failed",e);actor.dropMessage(5,"Damage skin operation failed; check server logs.");}}
}
