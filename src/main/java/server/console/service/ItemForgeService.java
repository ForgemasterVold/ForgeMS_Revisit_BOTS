package server.console.service;

import client.Character;
import client.Client;
import client.inventory.Equip;
import client.inventory.Inventory;
import client.inventory.InventoryType;
import client.inventory.Item;
import client.inventory.ModifyInventory;
import client.inventory.manipulator.InventoryManipulator;
import constants.inventory.ItemConstants;
import net.server.Server;
import net.server.world.World;
import server.ItemInformationProvider;
import server.console.ConsoleActivityService;
import server.console.ConsoleAuditService;
import server.console.ConsolePermissions;
import server.console.model.ConsoleActionResult;
import server.console.model.ConsoleActor;
import server.console.model.ConsoleInventoryItem;
import tools.PacketCreator;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.Comparator;

/** GM-owned, inventory-backed batch scroll workstation. */
public final class ItemForgeService {
    public static final int MAX_SCROLL_APPLICATIONS = 99;
    private static final ItemForgeService INSTANCE = new ItemForgeService();

    private ItemForgeService() {
    }

    public static ItemForgeService getInstance() {
        return INSTANCE;
    }

    public Availability availability() {
        return Availability.AVAILABLE;
    }

    public ConsoleActionResult forge(ConsoleActor actor, ForgeRequest request) {
        if (!ConsolePermissions.canUseItemForge(actor)) {
            return ConsoleActionResult.failure("The acting staff member cannot use Scrolling Forge.");
        }
        if (request == null) {
            return ConsoleActionResult.failure("A Scrolling Forge request is required.");
        }
        if (request.equipmentInventory() != InventoryType.EQUIP
                || request.scrollInventory() != InventoryType.USE) {
            return ConsoleActionResult.failure("Use an unequipped EQUIP item and a USE inventory scroll.");
        }
        Character staff = findOnline(actor.characterId());
        Character target = findOnline(request.equipmentOwnerCharacterId());
        if (staff == null) {
            return ConsoleActionResult.failure("The acting GM is no longer online.");
        }
        if (target == null) {
            return ConsoleActionResult.failure("The selected target player is no longer online.");
        }
        return applyScrolls(target, staff, actor, request);
    }

    public List<ConsoleInventoryItem> compatibleScrolls(
            ConsoleActor actor, int targetCharacterId, short equipmentSlot
    ) {
        if (!ConsolePermissions.canUseItemForge(actor)) {
            return List.of();
        }
        Character staff = findOnline(actor.characterId());
        Character target = findOnline(targetCharacterId);
        if (staff == null || target == null) {
            return List.of();
        }
        Item equipmentItem = target.getInventory(InventoryType.EQUIP).getItem(equipmentSlot);
        if (!(equipmentItem instanceof Equip)) {
            return List.of();
        }
        ItemInformationProvider information = ItemInformationProvider.getInstance();
        List<ConsoleInventoryItem> compatible = new ArrayList<>();
        for (Item scroll : new ArrayList<>(staff.getInventory(InventoryType.USE).list())) {
            if (scroll.getItemId() / 10_000 != 204
                    || !isCompatible(information, scroll.getItemId(), equipmentItem.getItemId())) {
                continue;
            }
            compatible.add(new ConsoleInventoryItem(
                    InventoryType.USE, scroll.getPosition(), scroll.getItemId(), itemName(scroll.getItemId()),
                    scroll.getQuantity(), scroll.getOwner() == null ? "" : scroll.getOwner(),
                    scroll.getExpiration()));
        }
        compatible.sort(Comparator.comparing(ConsoleInventoryItem::itemName)
                .thenComparingInt(ConsoleInventoryItem::slot));
        return List.copyOf(compatible);
    }

    private ConsoleActionResult applyScrolls(
            Character target, Character staff, ConsoleActor actor, ForgeRequest request
    ) {
        Client targetClient = target.getClient();
        Client staffClient = staff.getClient();
        Client first = target.getId() <= staff.getId() ? targetClient : staffClient;
        Client second = first == targetClient ? staffClient : targetClient;
        if (!first.tryacquireClient()) {
            return ConsoleActionResult.failure("The target or acting GM is busy. Try Scrolling Forge again.");
        }
        boolean secondAcquired = false;
        try {
            if (second != first) {
                if (!second.tryacquireClient()) {
                    return ConsoleActionResult.failure("The target or acting GM is busy. Try Scrolling Forge again.");
                }
                secondAcquired = true;
            }
            Inventory equipInventory = target.getInventory(InventoryType.EQUIP);
            Inventory useInventory = staff.getInventory(InventoryType.USE);
            Item equipmentItem = equipInventory.getItem(request.equipmentSlot());
            Item scrollItem = useInventory.getItem(request.scrollSlot());
            if (!(equipmentItem instanceof Equip equipment)) {
                return ConsoleActionResult.failure("The selected equipment is no longer in that EQUIP slot.");
            }
            if (scrollItem == null || scrollItem.getItemId() / 10_000 != 204) {
                return ConsoleActionResult.failure("The selected USE item is not an equipment scroll.");
            }
            if (scrollItem.getQuantity() < request.scrollApplications()) {
                return ConsoleActionResult.failure("The acting GM does not have enough of that scroll.");
            }

            ItemInformationProvider itemInformation = ItemInformationProvider.getInstance();
            Map<String, Integer> scrollStats = itemInformation.getEquipStats(scrollItem.getItemId());
            if (scrollStats == null || !scrollStats.containsKey("success")
                    || !isCompatible(itemInformation, scrollItem.getItemId(), equipment.getItemId())) {
                return ConsoleActionResult.failure("That scroll is incompatible with the selected equipment.");
            }

            int attempts = 0;
            int successes = 0;
            boolean destroyed = false;
            for (int index = 0; index < request.scrollApplications(); index++) {
                if (equipment.getLevel() >= Equip.MAX_SCROLL_LEVEL) break;
                if (!ItemConstants.isCleanSlate(scrollItem.getItemId())
                        && !ItemConstants.isModifierScroll(scrollItem.getItemId())
                        && equipment.getUpgradeSlots() < 1 && !staff.isGM()) {
                    break;
                }
                int oldLevel = equipment.getLevel();
                byte oldSlots = equipment.getUpgradeSlots();
                short oldFlag = equipment.getFlag();
                Item result = itemInformation.scrollEquipWithId(
                        equipment, scrollItem.getItemId(), false, 0, staff.isGM());
                InventoryManipulator.removeFromSlot(
                        staffClient, InventoryType.USE, request.scrollSlot(), (short) 1, false);
                attempts++;
                if (result == null) {
                    equipInventory.removeSlot(request.equipmentSlot());
                    targetClient.sendPacket(PacketCreator.modifyInventory(
                            true, List.of(new ModifyInventory(3, equipment))));
                    destroyed = true;
                    break;
                }
                equipment = (Equip) result;
                if (equipment.getLevel() > oldLevel || staff.isGM() || equipment.getUpgradeSlots() > oldSlots
                        || equipment.getFlag() != oldFlag) {
                    successes++;
                }
            }
            if (attempts == 0) {
                return ConsoleActionResult.failure("The equipment has no usable slots for that scroll.");
            }
            if (!destroyed) {
                targetClient.sendPacket(PacketCreator.modifyInventory(true, List.of(
                        new ModifyInventory(3, equipment), new ModifyInventory(0, equipment))));
            }
            target.saveCharToDB();
            if (staff.getId() != target.getId()) {
                staff.saveCharToDB();
            }

            String details = "equipment=" + equipmentItem.getItemId()
                    + " scroll=" + scrollItem.getItemId() + " attempts=" + attempts
                    + " successes=" + successes + " destroyed=" + destroyed;
            ConsoleAuditService.getInstance().record(actor, "CONSOLE_SCROLLING_FORGE", target, details);
            ConsoleActivityService.getInstance().action(actor,
                    "used Scrolling Forge on " + target.getName() + ": "
                            + itemName(equipmentItem.getItemId()) + " x" + attempts
                            + " using " + itemName(scrollItem.getItemId()) + ".");
            if (destroyed) {
                ConsoleActivityService.getInstance().warn("Scrolling Forge equipment was destroyed by a cursed scroll.");
            } else {
                ConsoleActivityService.getInstance().success("Scrolling Forge operation completed.");
            }
            return ConsoleActionResult.success("Applied " + attempts + " scroll(s); " + successes
                    + " succeeded" + (destroyed ? "; the equipment was destroyed." : "."));
        } catch (RuntimeException exception) {
            ConsoleActivityService.getInstance().error("Scrolling Forge failed. See the server log.", exception);
            return ConsoleActionResult.failure("Scrolling Forge failed safely. See the server log.");
        } finally {
            if (secondAcquired) {
                second.releaseClient();
            }
            first.releaseClient();
        }
    }

    private static boolean isCompatible(ItemInformationProvider information, int scrollId, int equipmentId) {
        List<Integer> requirements = information.getScrollReqs(scrollId);
        if (!requirements.isEmpty()) return requirements.contains(equipmentId);
        if (ItemConstants.isChaosScroll(scrollId) || ItemConstants.isCleanSlate(scrollId)) return true;
        if (scrollId / 100 == 20492) {
            int equipmentType = equipmentId / 10_000;
            return equipmentType == 111 || equipmentType == 112 || equipmentType == 113;
        }
        int scrollCategory = (scrollId / 100) % 100;
        int equipmentCategory = (equipmentId / 10_000) % 100;
        return scrollCategory == equipmentCategory;
    }

    private static Character findOnline(int characterId) {
        for (World world : Server.getInstance().getWorlds()) {
            Character character = world.getPlayerStorage().getCharacterById(characterId);
            if (character != null && character.isLoggedinWorld()) return character;
        }
        return null;
    }

    private static String itemName(int itemId) {
        String name = ItemInformationProvider.getInstance().getName(itemId);
        return name == null || name.isBlank() ? Integer.toString(itemId) : name;
    }

    public enum Availability { AVAILABLE }

    public record ForgeRequest(int equipmentOwnerCharacterId, InventoryType equipmentInventory,
                               short equipmentSlot, InventoryType scrollInventory,
                               short scrollSlot, int scrollApplications) {
        public ForgeRequest {
            if (scrollApplications < 1 || scrollApplications > MAX_SCROLL_APPLICATIONS) {
                throw new IllegalArgumentException("Scrolling Forge supports 1 to " + MAX_SCROLL_APPLICATIONS + " scrolls per batch");
            }
        }
    }
}
