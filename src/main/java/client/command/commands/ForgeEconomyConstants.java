package client.command.commands;

import constants.id.ItemId;

import java.time.Duration;

public final class ForgeEconomyConstants {

    public static final int GOLDEN_MAPLE_LEAF_ID = ItemId.GOLDEN_MAPLE_LEAF;
    public static final int MESOS_PER_GOLDEN_MAPLE_LEAF = 2_000_000_000;
    public static final int NX_CLAIM_AMOUNT = 1_337;
    public static final int NX_CLAIM_LIMIT = 5;
    public static final Duration NX_CLAIM_WINDOW = Duration.ofHours(2);
    public static final int NX_LEVEL_INTERVAL = 20;
    public static final int NX_LEVEL_REWARD = 999;

    private ForgeEconomyConstants() {
        // Utility class.
    }
}
