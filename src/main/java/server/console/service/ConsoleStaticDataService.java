package server.console.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import provider.DataDirectoryEntry;
import provider.DataFileEntry;
import provider.DataProvider;
import provider.DataProviderFactory;
import provider.wz.WZFiles;
import net.server.Server;
import net.server.channel.Channel;
import net.server.world.World;
import server.maps.MapFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Bounded, immutable reference data loaded once for staff-console selectors. */
public final class ConsoleStaticDataService {
    private static final Logger log = LoggerFactory.getLogger(ConsoleStaticDataService.class);
    private static final int MAX_MAPS = 5_000;
    private static final ConsoleStaticDataService INSTANCE = new ConsoleStaticDataService();

    private volatile StaticDataSnapshot snapshot;

    private ConsoleStaticDataService() {
    }

    public static ConsoleStaticDataService getInstance() {
        return INSTANCE;
    }

    public List<MapReference> maps() {
        return loadOnce().maps();
    }

    public List<Integer> channelIds() {
        return loadOnce().channelIds();
    }

    public boolean isLoaded() {
        return snapshot != null;
    }

    /**
     * Loads the bounded WZ map reference catalog and the channels that the running
     * server actually created. The immutable snapshot is retained for this server
     * process and is never reparsed by tab redraws or search keystrokes.
     */
    public StaticDataSnapshot loadOnce() {
        StaticDataSnapshot current = snapshot;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (snapshot == null) {
                List<MapReference> maps = loadMaps();
                List<Integer> channels = loadChannels();
                snapshot = new StaticDataSnapshot(maps, channels);
                log.info("ForgeMS console static data loaded: {} maps, channels {}",
                        maps.size(), channels);
            }
            return snapshot;
        }
    }

    private static List<MapReference> loadMaps() {
        try {
            DataProvider provider = DataProviderFactory.getDataProvider(WZFiles.MAP);
            Map<Integer, MapReference> catalog = new LinkedHashMap<>();
            collect(provider.getRoot(), "", catalog);
            return catalog.values().stream()
                    .sorted(Comparator.comparingInt(MapReference::mapId))
                    .limit(MAX_MAPS)
                    .toList();
        } catch (RuntimeException exception) {
            log.error("Could not preload the ForgeMS console map catalog", exception);
            return List.of();
        }
    }

    private static List<Integer> loadChannels() {
        TreeSet<Integer> channelIds = new TreeSet<>();
        for (World world : Server.getInstance().getWorlds()) {
            for (Channel channel : world.getChannels()) {
                channelIds.add(channel.getId());
            }
        }
        return List.copyOf(new ArrayList<>(channelIds));
    }

    private static void collect(
            DataDirectoryEntry directory,
            String parentPath,
            Map<Integer, MapReference> catalog
    ) {
        if (directory == null || catalog.size() >= MAX_MAPS) {
            return;
        }
        String directoryPath = parentPath.isBlank()
                ? directory.getName()
                : parentPath + "/" + directory.getName();
        for (DataFileEntry file : directory.getFiles()) {
            if (catalog.size() >= MAX_MAPS) break;
            String name = file.getName();
            if (!name.matches("\\d{9}\\.img")) continue;
            int mapId = Integer.parseInt(name.substring(0, 9));
            String street = clean(MapFactory.loadStreetName(mapId));
            String place = clean(MapFactory.loadPlaceName(mapId));
            String displayName = displayName(street, place);
            String keyName = directoryPath + "/" + name;
            catalog.putIfAbsent(mapId, new MapReference(mapId, keyName, displayName));
        }
        for (DataDirectoryEntry child : directory.getSubdirectories()) {
            collect(child, directoryPath, catalog);
        }
    }

    private static String displayName(String street, String place) {
        if (!street.isBlank() && !place.isBlank() && !street.equalsIgnoreCase(place)) {
            return street + " — " + place;
        }
        if (!place.isBlank()) return place;
        if (!street.isBlank()) return street;
        return "Unknown map";
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    public record MapReference(int mapId, String keyName, String displayName) {}

    public record StaticDataSnapshot(List<MapReference> maps, List<Integer> channelIds) {
        public StaticDataSnapshot {
            maps = List.copyOf(maps);
            channelIds = List.copyOf(channelIds);
        }
    }
}
