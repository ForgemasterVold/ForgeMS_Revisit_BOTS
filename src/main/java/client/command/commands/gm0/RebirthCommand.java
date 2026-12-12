package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.Job;
import client.command.Command;
import config.YamlConfig;

public class RebirthCommand extends Command {

    {
        setDescription("Perform a manual rebirth.");
    }

    protected Job startingJob() { return Job.BEGINNER; }

    @Override
    public void execute(Client c, String[] params) {
        Character player = c.getPlayer();

        if (!YamlConfig.config.server.USE_REBIRTH_SYSTEM) {
            player.dropMessage(5, "The rebirth system is currently disabled.");
            return;
        }
        if (player.getLevel() != player.getRebirthRequiredLevel()) {
            player.dropMessage(5, "You must be level " + player.getRebirthRequiredLevel() + " to rebirth.");
            return;
        }

        if (player.executeReborn(startingJob())) {
            player.dropMessage(5, "Rebirth complete as " + (startingJob() == Job.LEGEND ? "Legend (Aran path)" : startingJob() == Job.NOBLESSE ? "Noblesse (Cygnus path)" : "Wanderer")
                    + ". Total rebirths: " + player.getReborns() + ". Use @job for advancement.");
        } else {
            player.dropMessage(5, "Rebirth could not be completed. Please contact a staff member.");
        }
    }
}
