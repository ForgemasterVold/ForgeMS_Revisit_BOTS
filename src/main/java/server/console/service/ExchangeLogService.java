package server.console.service;

import client.Character;
import client.inventory.Equip;
import client.inventory.Item;
import database.exchange.ExchangeLogDao;
import database.exchange.ExchangeLogDao.ExchangeItemRow;
import database.exchange.ExchangeLogDao.ExchangeRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import server.ItemInformationProvider;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Durable ledger for completed ForgeMS exchanges and direct player trades. */
public final class ExchangeLogService {
    private static final Logger log = LoggerFactory.getLogger(ExchangeLogService.class);
    private static final ExchangeLogService INSTANCE = new ExchangeLogService(new ExchangeLogDao());

    private final ExchangeLogDao dao;

    private ExchangeLogService(ExchangeLogDao dao) {
        this.dao = dao;
    }

    public static ExchangeLogService getInstance() {
        return INSTANCE;
    }

    public void recordBeltExchange(Character character, int consumedBeltId, int awardedBeltId, long rebirths) {
        if (character == null || awardedBeltId <= 0) {
            return;
        }
        List<ExchangeItemRow> items = new ArrayList<>();
        if (consumedBeltId > 0) {
            items.add(item("CONSUMED", consumedBeltId, 1, ""));
        }
        items.add(item("RECEIVED", awardedBeltId, 1, ""));
        persist(new ExchangeRow(0, Instant.now(), "BELT", character.getId(), character.getName(),
                0, "", 0, 0, "rebirths=" + rebirths, items));
    }

    public void recordMsiExchange(Character character, Equip equipment) {
        if (character == null || equipment == null) {
            return;
        }
        String details = "slot=" + equipment.getPosition()
                + " str=" + equipment.getStr() + " dex=" + equipment.getDex()
                + " int=" + equipment.getInt() + " luk=" + equipment.getLuk()
                + " watk=" + equipment.getWatk() + " matk=" + equipment.getMatk();
        persist(new ExchangeRow(0, Instant.now(), "MSI", character.getId(), character.getName(),
                0, "", 0, 0, "MSI equipment forged", List.of(
                item("MODIFIED", equipment.getItemId(), 1, details))));
    }

    public void recordPlayerTrade(
            Character actorA,
            Character actorB,
            long actorAMesos,
            List<Item> actorAItems,
            long actorBMesos,
            List<Item> actorBItems
    ) {
        if (actorA == null || actorB == null) {
            return;
        }
        List<ExchangeItemRow> items = new ArrayList<>();
        actorAItems.forEach(item -> items.add(item("A_TO_B", item.getItemId(), item.getQuantity(), itemDetails(item))));
        actorBItems.forEach(item -> items.add(item("B_TO_A", item.getItemId(), item.getQuantity(), itemDetails(item))));
        persist(new ExchangeRow(0, Instant.now(), "PLAYER_TRADE",
                actorA.getId(), actorA.getName(), actorB.getId(), actorB.getName(),
                actorAMesos, actorBMesos, "Completed direct player trade", items));
    }

    public List<ExchangeRow> recent(int limit) {
        return dao.findRecent(limit);
    }

    private void persist(ExchangeRow row) {
        try {
            dao.insert(row);
        } catch (RuntimeException exception) {
            // A logging outage must never consume an exchange or break a completed player trade.
            log.error("Failed to persist {} exchange for {}", row.type(), row.actorAName(), exception);
        }
    }

    private static ExchangeItemRow item(String direction, int itemId, int quantity, String details) {
        String name = ItemInformationProvider.getInstance().getName(itemId);
        return new ExchangeItemRow(direction, itemId,
                name == null || name.isBlank() ? "Unknown item" : name,
                quantity, Objects.requireNonNullElse(details, ""));
    }

    private static String itemDetails(Item item) {
        if (item instanceof Equip equip) {
            return "str=" + equip.getStr() + " dex=" + equip.getDex()
                    + " int=" + equip.getInt() + " luk=" + equip.getLuk()
                    + " watk=" + equip.getWatk() + " matk=" + equip.getMatk()
                    + " slots=" + equip.getUpgradeSlots() + " level=" + equip.getLevel();
        }
        return "slot=" + item.getPosition();
    }
}
