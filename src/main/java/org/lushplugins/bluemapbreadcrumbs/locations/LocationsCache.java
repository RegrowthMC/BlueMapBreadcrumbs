package org.lushplugins.bluemapbreadcrumbs.locations;

import com.flowpowered.math.vector.Vector3d;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import de.bluecolored.bluemap.api.BlueMapAPI;
import de.bluecolored.bluemap.api.markers.LineMarker;
import de.bluecolored.bluemap.api.markers.MarkerSet;
import de.bluecolored.bluemap.api.math.Color;
import de.bluecolored.bluemap.api.math.Line;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.lushplugins.bluemapbreadcrumbs.BlueMapBreadcrumbs;
import org.lushplugins.bluemapbreadcrumbs.markers.BreadcrumbMarkers;

import java.time.Duration;
import java.util.*;

public class LocationsCache {
    private final Map<UUID, Locations> locations = new HashMap<>();

    public Collection<Vector3d> get(UUID uuid) {
        Locations locations = this.locations.get(uuid);
        return locations != null ? locations.positions() : Collections.emptyList();
    }

    public void add(Player player) {
        add(player.getUniqueId(), player.getWorld(), player.getLocation(), player.getName());
    }

    public void add(UUID uuid, World world, Location location) {
        Player player = Bukkit.getPlayer(uuid);
        add(uuid, world, location, player != null ? player.getName() : null);
    }

    private void add(UUID uuid, World world, Location location, String playerName) {
        int locationLifespan = BlueMapBreadcrumbs.getInstance().getConfigManager().getTrackingDuration();

        Locations trail = locations.compute(uuid, (id, current) -> {
            if (current == null || !current.worldName().equalsIgnoreCase(world.getName())) {
                return new Locations(world.getName(), locationLifespan, () -> refreshMarkers(id));
            }
            return current;
        });
        trail.playerName = playerName;
        trail.add(location);

        refreshMarkers(uuid);
    }

    public void invalidate(UUID uuid) {
        locations.remove(uuid);
        BreadcrumbMarkers.removeBreadcrumbsFor(uuid);
    }

    public void clear() {
        locations.clear();
    }

    public void refreshMarkers(UUID uuid) {
        String uuidString = uuid.toString();
        Locations locations = this.locations.get(uuid);
        if (locations == null) {
            BreadcrumbMarkers.removeBreadcrumbsFor(uuid);
            return;
        }

        String label = locations.playerName != null ? locations.playerName : uuidString;
        BlueMapAPI.getInstance().flatMap(api -> api.getWorld(locations.worldName())).ifPresent(world -> {
            world.getMaps().forEach(map -> {
                MarkerSet markers = map.getMarkerSets().get(BreadcrumbMarkers.MARKER_SET_ID);
                if (markers == null) {
                    return;
                }

                Collection<Vector3d> points = get(uuid);
                if (points.size() >= 2) {
                    LineMarker marker = LineMarker.builder()
                        .label(label)
                        .line(new Line(points))
                        .lineColor(uuidToColor(uuid))
                        .depthTestEnabled(false)
                        .build();

                    markers.put(uuidString, marker);
                } else {
                    markers.remove(uuidString);
                }
            });
        });
    }

    private static Color uuidToColor(UUID uuid) {
        long bits = uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits();

        int red = (int) ((bits >>> 16) & 0xFF);
        int green = (int) ((bits >>> 8) & 0xFF);
        int blue = (int) (bits & 0xFF);

        return new Color(red, green, blue);
    }

    public static final class Locations {
        private static int locationIndex = 0;

        /**
         * The world name associated to the list of positions
         */
        private final String worldName;
        private String playerName;
        /**
         * A cache of positions, with an incrementing int key to order by
         */
        private final Cache<Integer, Vector3d> positions;

        public Locations(String worldName, int positionLifespan, Runnable removalListener) {
            this.worldName = worldName;
            this.positions = CacheBuilder.newBuilder()
                .expireAfterWrite(Duration.ofSeconds(positionLifespan))
                .removalListener((_) -> removalListener.run())
                .build();
        }

        public String worldName() {
            return worldName;
        }

        /**
         * @return an ordered list of positions
         */
        public List<Vector3d> positions() {
            // We create a separate list so that there are no concurrency issues
            List<Map.Entry<Integer, Vector3d>> entries = new ArrayList<>(positions.asMap().entrySet());
            return entries.stream()
                .sorted(Comparator.comparingInt(Map.Entry<Integer, Vector3d>::getKey))
                .map(Map.Entry::getValue)
                .toList();
        }

        public void add(Location location) {
            positions.put(locationIndex++, new Vector3d(location.getX(), location.getY(), location.getZ()));
        }
    }
}
