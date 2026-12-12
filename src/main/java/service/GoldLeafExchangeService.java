package service;

import client.Character;
import client.Client;
import client.command.commands.ForgeEconomyConstants;
import client.inventory.manipulator.InventoryManipulator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.PacketCreator;

import java.util.Objects;

public class GoldLeafExchangeService {
    private static final Logger log = LoggerFactory.getLogger(GoldLeafExchangeService.class);
    private static final GoldLeafExchangeService INSTANCE =
            new GoldLeafExchangeService(GoldLeafProgressService.getInstance());

    private final GoldLeafProgressService progressService;

    public GoldLeafExchangeService() {
        this(GoldLeafProgressService.getInstance());
    }

    GoldLeafExchangeService(GoldLeafProgressService progressService) {
        this.progressService = Objects.requireNonNull(progressService);
    }

    public static GoldLeafExchangeService getInstance() {
        return INSTANCE;
    }

    public ExchangeResult exchangeOne(Character character) {
        Objects.requireNonNull(character);

        synchronized (character) {
            int leafId = ForgeEconomyConstants.GOLDEN_MAPLE_LEAF_ID;
            int exchangeCost = ForgeEconomyConstants.MESOS_PER_GOLDEN_MAPLE_LEAF;
            Client client = character.getClient();

            if (character.getMeso() < exchangeCost) {
                return ExchangeResult.INSUFFICIENT_MESOS;
            }
            if (!InventoryManipulator.checkSpace(client, leafId, 1, "")) {
                return ExchangeResult.INVENTORY_FULL;
            }

            try {
                if (!InventoryManipulator.addById(client, leafId, (short) 1, "", -1)) {
                    return ExchangeResult.ITEM_AWARD_FAILED;
                }
                character.gainMeso(-exchangeCost, true);
                client.sendPacket(PacketCreator.getShowItemGain(leafId, (short) 1, true));
            } catch (RuntimeException e) {
                log.error("Gold Leaf exchange failed for character {}", character.getId(), e);
                return ExchangeResult.ITEM_AWARD_FAILED;
            }

            try {
                progressService.recordSuccessfulExchange(character, 1);
                return ExchangeResult.SUCCESS;
            } catch (RuntimeException e) {
                log.error("Gold Leaf exchange completed but lifetime tracking failed for character {}",
                        character.getId(), e);
                return ExchangeResult.SUCCESS_TRACKING_FAILED;
            }
        }
    }

    public enum ExchangeResult {
        SUCCESS,
        SUCCESS_TRACKING_FAILED,
        INSUFFICIENT_MESOS,
        INVENTORY_FULL,
        ITEM_AWARD_FAILED
    }
}
