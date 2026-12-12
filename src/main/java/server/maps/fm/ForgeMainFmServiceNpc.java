package server.maps.fm;

import java.awt.Point;
import java.util.List;
import java.util.Map;

/** Permanent ForgeMS service layout in the main Free Market entrance. */
public enum ForgeMainFmServiceNpc {
    STARTER_GUIDE("Paul / ForgeMS Welcome", 9000000, "forge_arrival", ServiceArea.TRAVEL_AND_PROGRESSION,
            new Point(1581, 34), 97),
    TAXI("Taxi", 1012000, "1012000", ServiceArea.TRAVEL_AND_PROGRESSION,
            new Point(-300, 34), 86),
    JOB_ADVANCEMENT("Job Advancement", 9200000, "9200000", ServiceArea.TRAVEL_AND_PROGRESSION,
            new Point(-150, 34), 84),
    BELT_EXCHANGE("Belt Exchange", 1022003, "1022003", ServiceArea.EQUIPMENT_AND_PROGRESSION,
            new Point(20, 34), 82),
    MSI_EXCHANGE("MSI Exchange", 1022004, "1022004", ServiceArea.EQUIPMENT_AND_PROGRESSION,
            new Point(150, 34), 80),
    FREDRICK("Fredrick", 9030000, "9030000", ServiceArea.CONVENIENCE_ECONOMY_AND_COSMETICS,
            new Point(83, -179), 31),
    QUICK_SHOP("Olaf / Quick Shop", 1002101, "1002101", ServiceArea.CONVENIENCE_ECONOMY_AND_COSMETICS,
            new Point(185, -176), 32),
    STYLE_CHANGER("Style Changer", 9120101, "9120101", ServiceArea.CONVENIENCE_ECONOMY_AND_COSMETICS,
            new Point(300, 34), 78),
    STORAGE("Mr. Oh / Storage", 1061008, "1061008", ServiceArea.CONVENIENCE_ECONOMY_AND_COSMETICS,
            new Point(288, -176), 35),
    CHAIR_MOUNT_TEST_SHOP("Shanks / Chair and Mount Test Shop", 22000, "forge_chair_shop", ServiceArea.CONVENIENCE_ECONOMY_AND_COSMETICS,
            new Point(298, -326), 110),
    IOC_EVENT_TEST_SHOP("Vicious / IOC Event Test Shop", 1012002, "forge_ioc_shop", ServiceArea.CONVENIENCE_ECONOMY_AND_COSMETICS,
            new Point(500, 34), 77);

    public static final int MAIN_FREE_MARKET = 910000000;

    private final String serviceName;
    private final int npcId;
    private final String scriptName;
    private final ServiceArea serviceArea;
    private final Point position;
    private final int foothold;

    ForgeMainFmServiceNpc(
            String serviceName,
            int npcId,
            String scriptName,
            ServiceArea serviceArea,
            Point position,
            int foothold
    ) {
        this.serviceName = serviceName;
        this.npcId = npcId;
        this.scriptName = scriptName;
        this.serviceArea = serviceArea;
        this.position = position;
        this.foothold = foothold;
    }

    public String serviceName() {
        return serviceName;
    }

    public int npcId() {
        return npcId;
    }

    public String scriptName() {
        return scriptName;
    }

    public ServiceArea serviceArea() {
        return serviceArea;
    }

    public Point position() {
        return new Point(position);
    }

    public int foothold() {
        return foothold;
    }

    public static ForgeMainFmServiceNpc find(int mapId, int npcId) {
        if (mapId != MAIN_FREE_MARKET) return null;
        for (ForgeMainFmServiceNpc service : values()) {
            if (service.npcId == npcId) return service;
        }
        return null;
    }

    /** Force these service NPCs to request server dialogue instead of embedded GMS dialogue. */
    public static Map<Integer, String> clientScriptOverrides() {
        return Map.of(2101, "Mai / ForgeMS Starter",
                STARTER_GUIDE.npcId, STARTER_GUIDE.serviceName,
                JOB_ADVANCEMENT.npcId, JOB_ADVANCEMENT.serviceName,
                QUICK_SHOP.npcId, QUICK_SHOP.serviceName,
                STORAGE.npcId, STORAGE.serviceName,
                1012103, "Natalie / Boss Spawner",
                CHAIR_MOUNT_TEST_SHOP.npcId, CHAIR_MOUNT_TEST_SHOP.serviceName,
                IOC_EVENT_TEST_SHOP.npcId, IOC_EVENT_TEST_SHOP.serviceName);
    }

    public static List<ForgeMainFmServiceNpc> layout() {
        return List.of(values());
    }

    public enum ServiceArea {
        TRAVEL_AND_PROGRESSION,
        EQUIPMENT_AND_PROGRESSION,
        CONVENIENCE_ECONOMY_AND_COSMETICS
    }
}
