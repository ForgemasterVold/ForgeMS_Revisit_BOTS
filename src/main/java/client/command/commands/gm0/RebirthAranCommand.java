package client.command.commands.gm0;
import client.Job;
public class RebirthAranCommand extends RebirthCommand {
    { setDescription("Rebirth onto the Aran path."); }
    @Override protected Job startingJob() { return Job.LEGEND; }
}
