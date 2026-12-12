package client.command.commands.gm0;

import client.Character;
import client.Client;
import client.command.Command;
import client.command.commands.ForgeEconomyConstants;
import service.NxRewardService;
import service.NxRewardService.ClaimResult;

import java.time.Duration;

/** Player-facing claim command for ForgeMS account NX Credit. */
public class NxCommand extends Command {
    public NxCommand() {
        setDescription("Claim 1,337 NX Credit, up to five times per rolling two-hour window.");
    }

    @Override
    public void execute(Client client, String[] params) {
        Character player = client.getPlayer();
        ClaimResult result = NxRewardService.getInstance().claim(player);

        switch (result.status()) {
            case AWARDED -> {
                player.dropMessage(5,
                        "Claimed " + format(ForgeEconomyConstants.NX_CLAIM_AMOUNT)
                                + " NX Credit. Claims used: " + result.claimsUsed()
                                + "/" + ForgeEconomyConstants.NX_CLAIM_LIMIT + ".");
                player.dropMessage(5, "Current NX Credit: " + format(result.nxBalance()) + ".");
                if (result.claimsRemaining() == 0) {
                    player.dropMessage(5,
                            "All five claims are used. Your next claim becomes available in "
                                    + formatWait(result.untilNextClaim()) + ".");
                }
            }
            case RATE_LIMITED -> {
                player.dropMessage(5,
                        "You have used all " + ForgeEconomyConstants.NX_CLAIM_LIMIT
                                + " NX claims in the rolling two-hour window.");
                player.dropMessage(5,
                        "Your next claim becomes available in "
                                + formatWait(result.untilNextClaim()) + ".");
            }
            case BALANCE_LIMIT -> player.dropMessage(5,
                    "Your NX Credit balance is too high to receive another reward. Spend some NX and try again.");
            case ERROR -> player.dropMessage(5,
                    "The NX reward service could not complete your claim. Please contact a staff member.");
        }
    }

    static String formatWait(Duration duration) {
        long totalMinutes = Math.max(1, (duration.toSeconds() + 59) / 60);
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        if (hours == 0) {
            return minutes + (minutes == 1 ? " minute" : " minutes");
        }
        if (minutes == 0) {
            return hours + (hours == 1 ? " hour" : " hours");
        }
        return hours + (hours == 1 ? " hour " : " hours ")
                + minutes + (minutes == 1 ? " minute" : " minutes");
    }

    private static String format(int value) {
        return String.format("%,d", value);
    }
}
