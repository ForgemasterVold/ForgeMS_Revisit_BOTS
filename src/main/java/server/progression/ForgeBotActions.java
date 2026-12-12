package server.progression;

import client.Character;
import client.BotClient;
import client.Job;
import client.inventory.*;
import client.inventory.manipulator.InventoryManipulator;
import config.YamlConfig;
import server.*;
import server.maps.boss.ForgeBossEncounter;
import service.GoldLeafExchangeService;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Session-only bot integration. No synthetic character IDs are written to DB. */
public final class ForgeBotActions {
    private ForgeBotActions() {}
    private static final Map<Integer, State> states = new ConcurrentHashMap<>();
    private static final class State {
        long nextTick;
        long nextShop;
        final int baseClass;
        State(Character bot) { baseClass = Math.max(1, Math.min(4, bot.getJob().getId() / 100)); }
    }
    public static boolean isManaged(Character bot) {
        return bot != null && bot.getClient() instanceof BotClient && states.containsKey(bot.getId());
    }
    public static void initialize(Character bot) {
        if (!(bot.getClient() instanceof BotClient) || bot.getClient().getPlayer() != bot)
            throw new IllegalStateException("A bot must own its client before progression starts");
        bot.setReborns(0);
        bot.setLifetimeGoldLeavesEarned(0);
        bot.gainMeso(-bot.getMeso(), false);
        bot.setExp(0);
        bot.setAutoRebirth(true);
        bot.setAutoGoldLeaf(true);
        // Seeded population levels are retained; template wealth/progression is not.
        bot.updateStrDexIntLuk(4);
        bot.changeRemainingAp(Math.max(0, bot.getLevel() - 1) * 5, true);
        for (InventoryType type : new InventoryType[]{InventoryType.EQUIP, InventoryType.EQUIPPED, InventoryType.ETC}) {
            Inventory inv = bot.getInventory(type);
            for (Item item : new ArrayList<>(inv.list())) {
                if (item.getItemId() == client.command.commands.ForgeEconomyConstants.GOLDEN_MAPLE_LEAF_ID
                        || item.getItemId() >= 1132000 && item.getItemId() <= 1132009)
                    inv.removeItem(item.getPosition());
            }
        }
        states.put(bot.getId(), new State(bot));
    }
    public static void remove(Character bot) { states.remove(bot.getId()); }

    public static void tick(Character bot) {
        if (!isManaged(bot) || !bot.isAlive() || bot.getMap() == null) return;
        State state = states.get(bot.getId());
        synchronized (bot) {
            long now = System.currentTimeMillis();
            if (now < state.nextTick) return;
            state.nextTick = now + 15_000;
            if (bot.getTrade() != null || bot.isChangingMaps() || bot.getJailExpirationTimeLeft() > 0) return;
            followPartyBoss(bot);
            if (bot.getLevel() == 200 && YamlConfig.config.server.USE_REBIRTH_SYSTEM) bot.executeReborn();
            if (bot.getLevel() >= 10 && bot.getJob().getId() / 100 == 0)
                bot.changeJob(Job.getById(state.baseClass * 100));
            allocateAp(bot);
            bot.tryAutoGoldLeafExchange();
            // Manual @goldleaf equivalent when affordable before the auto cap.
            if (bot.getMeso() >= client.command.commands.ForgeEconomyConstants.MESOS_PER_GOLDEN_MAPLE_LEAF)
                GoldLeafExchangeService.getInstance().exchangeOne(bot);
            upgradeBelt(bot);
            forgeMsi(bot);
            if (now >= state.nextShop) {
                state.nextShop = now + 120_000;
                buySupplies(bot);
                buyEquipment(bot, state.baseClass);
            }
        }
    }
    private static void allocateAp(Character bot) {
        int[] stats = {bot.getStr(), bot.getDex(), bot.getInt(), bot.getLuk()};
        int[] add = new int[4];
        int limit = Math.min(32767, YamlConfig.config.server.MAX_AP);
        int ap = bot.getRemainingAp();
        while (ap-- > 0) {
            int index = -1;
            for (int i = 0; i < 4; i++) if (stats[i] + add[i] < limit
                    && (index < 0 || stats[i] + add[i] < stats[index] + add[index])) index = i;
            if (index < 0) break;
            add[index]++;
        }
        bot.assignStrDexIntLuk(add[0], add[1], add[2], add[3]);
    }
    private static void followPartyBoss(Character bot) {
        if (bot.getParty() == null) return;
        Character leader = bot.getClient().getChannelServer().getPlayerStorage()
                .getCharacterById(bot.getParty().getLeaderId());
        if (leader == null || leader.getClient() instanceof BotClient || leader.getMapId() == bot.getMapId()) return;
        ForgeBossEncounter.findByMapId(leader.getMapId()).ifPresent(encounter ->
                ForgeTravelService.boss(bot, encounter));
    }
    public static boolean upgradeBelt(Character bot) {
        Item belt = bot.getInventory(InventoryType.EQUIPPED).getItem((short) -50);
        if (belt != null && !bot.getInventory(InventoryType.EQUIP).isFull())
            InventoryManipulator.unequip(bot.getClient(), (short) -50,
                    bot.getInventory(InventoryType.EQUIP).getNextFreeSlot());
        boolean upgraded = ForgeBeltService.exchangeNext(bot);
        for (Item item : bot.getInventory(InventoryType.EQUIP).list()) {
            if (item.getItemId() >= 1132000 && item.getItemId() <= 1132009) {
                InventoryManipulator.equip(bot.getClient(), item.getPosition(), (short) -50);
                break;
            }
        }
        return upgraded;
    }
    public static boolean forgeMsi(Character bot) {
        if (bot.getStr() < 32767 || bot.getDex() < 32767 || bot.getInt() < 32767 || bot.getLuk() < 32767) return false;
        for (Item item : bot.getInventory(InventoryType.EQUIP).list()) {
            if (!(item instanceof Equip equip) || ItemInformationProvider.getInstance().isCash(item.getItemId())) continue;
            if (equip.getStr() >= 32767 && equip.getDex() >= 32767 && equip.getInt() >= 32767 && equip.getLuk() >= 32767) continue;
            if (MsiExchangeService.completeExchange(bot, equip, 32767, 4, 32767)) {
                equipIfUpgrade(bot, equip);
                return true;
            }
        }
        return false;
    }
    private static long score(Equip equip) {
        return (long) equip.getStr() + equip.getDex() + equip.getInt() + equip.getLuk()
                + 5L * (equip.getWatk() + equip.getMatk());
    }
    private static boolean equipIfUpgrade(Character bot, Equip equip) {
        ItemInformationProvider ii = ItemInformationProvider.getInstance();
        for (short slot = -1; slot >= -50; slot--) {
            if (!ii.canWearEquipment(bot, equip, slot)) continue;
            Item current = bot.getInventory(InventoryType.EQUIPPED).getItem(slot);
            if (current instanceof Equip old && score(old) >= score(equip)) continue;
            InventoryManipulator.equip(bot.getClient(), equip.getPosition(), slot);
            return bot.getInventory(InventoryType.EQUIPPED).getItem(slot) == equip;
        }
        return false;
    }
    private static void buyEquipment(Character bot, int baseClass) {
        int classShop = switch (baseClass) { case 1 -> 9901001; case 2 -> 9901004;
            case 3 -> 9901003; default -> 9901002; };
        for (int shopId : new int[]{classShop, 9901008}) {
            Shop shop = ShopFactory.getInstance().getShop(shopId);
            if (shop == null) continue;
            for (ShopItem offer : shop.getOffers()) {
                if (offer.getItemId() / 1000000 != 1 || offer.getPrice() <= 0
                        || offer.getPrice() > bot.getMeso() / 2) continue;
                Equip preview = (Equip) ItemInformationProvider.getInstance().getEquipById(offer.getItemId());
                if (preview == null || ItemInformationProvider.getInstance().isCash(preview.getItemId())) continue;
                boolean useful = false;
                for (short slot = -1; slot >= -50; slot--) {
                    if (!ItemInformationProvider.getInstance().canWearEquipment(bot, preview, slot)) continue;
                    Item old = bot.getInventory(InventoryType.EQUIPPED).getItem(slot);
                    if (old == null || old instanceof Equip previous && score(preview) > score(previous)) useful = true;
                }
                if (!useful || !shop.buyForBot(bot, offer.getItemId(), (short) 1)) continue;
                Item bought = bot.getInventory(InventoryType.EQUIP).findById(offer.getItemId());
                if (bought instanceof Equip equip) equipIfUpgrade(bot, equip);
                return; // one affordable improvement per visit; no bulk buying
            }
        }
    }
    private static void buySupplies(Character bot) {
        Shop shop = ShopFactory.getInstance().getShop(9201060); // @qshop
        if (shop != null) {
            for (int item : new int[]{2000005, 2000002, 2000000}) {
                if (bot.getInventory(InventoryType.USE).countById(item) < 5
                        && shop.buyForBot(bot, item, (short) 5)) break;
            }
        }
        // Use purchased restorative items, not free HP/MP grants.
        for (Item item : new ArrayList<>(bot.getInventory(InventoryType.USE).list())) {
            if (item.getItemId() / 10000 != 200) continue;
            if (bot.getHp() >= bot.getMaxHp() && bot.getMp() >= bot.getMaxMp()) break;
            StatEffect effect = ItemInformationProvider.getInstance().getItemEffect(item.getItemId());
            if (effect != null && effect.applyTo(bot)) {
                InventoryManipulator.removeById(bot.getClient(), InventoryType.USE, item.getItemId(), 1, false, false);
                break;
            }
        }
    }
}
