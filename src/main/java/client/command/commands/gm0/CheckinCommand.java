package client.command.commands.gm0;
import client.Client;import client.command.Command;import server.DailyCheckinService;
public class CheckinCommand extends Command {{setDescription("Open the 28-day Daily Check-In window.");}@Override public void execute(Client c,String[] params){DailyCheckinService.open(c,false);}}
