package client.command.commands.gm0;
import client.Job;
public class RebirthCygnusCommand extends RebirthCommand {
    { setDescription("Rebirth onto the Cygnus Knights path."); }
    @Override protected Job startingJob() { return Job.NOBLESSE; }
}
