package org.lushplugins.bluemapbreadcrumbs.locations;

import com.flowpowered.math.vector.Vector3d;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import de.bluecolored.bluemap.api.markers.LineMarker;
import de.bluecolored.bluemap.api.markers.MarkerSet;
import de.bluecolored.bluemap.api.math.Color;
import de.bluecolored.bluemap.api.math.Line;
import org.bukkit.Location;
import org.lushplugins.bluemapbreadcrumbs.BlueMapBreadcrumbs;

import java.time.Duration;
import java.util.*;

public class LocationsCache {
    private final Map<UUID, Cache<Integer, Vector3d>> locations = new HashMap<>();
    private final MarkerSet markers = MarkerSet.builder()
        .label("Breadcrumbs")
        .defaultHidden(false)
        .toggleable(true)
        .sorting(1000)
        .build();
    private int locationIndex = 0;

    public Map<UUID, Cache<Integer, Vector3d>> getLocations() {
        return locations;
    }

    public Collection<Vector3d> get(UUID uuid) {
        Cache<Integer, Vector3d> cache = locations.get(uuid);
        if (cache == null) {
            return Collections.emptyList();
        }

        // We create a separate list so that there are no concurrency issues
        List<Map.Entry<Integer, Vector3d>> entries = new ArrayList<>(cache.asMap().entrySet());
        return entries.stream()
            .sorted(Comparator.comparingInt(Map.Entry<Integer, Vector3d>::getKey))
            .map(Map.Entry::getValue)
            .toList();
    }

    public void put(UUID uuid, Location location) {
        int locationLifespan = BlueMapBreadcrumbs.getInstance().getConfigManager().getTrackingDuration();
        Cache<Integer, Vector3d> cache = this.locations.computeIfAbsent(uuid, (uuid1) -> CacheBuilder.newBuilder()
            .expireAfterWrite(Duration.ofSeconds(locationLifespan))
            .removalListener((_) -> {
                Collection<Vector3d> points = get(uuid1);
                String uuidString = uuid1.toString();
                if (points.size() >= 2) {
                    LineMarker marker = LineMarker.builder()
                        .label(uuidString)
                        .line(new Line(points))
                        .lineColor(uuidToColor(uuid1))
                        .depthTestEnabled(false)
                        .build();
                    markers.put(uuidString, marker);
                } else {
                    markers.remove(uuidString);
                }
            })
            .build());

        cache.put(locationIndex++, new Vector3d(location.getX(), location.getY(), location.getZ()));
    }

    public void invalidate(UUID uuid) {
        locations.remove(uuid);
        markers.remove(uuid.toString());
    }

    public void clear() {
        locations.clear();
    }

    public MarkerSet getMarkers() {
        return markers;
    }

    private static Color uuidToColor(UUID uuid) {
        long bits = uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits();

        int red = (int) ((bits >>> 16) & 0xFF);
        int green = (int) ((bits >>> 8) & 0xFF);
        int blue = (int) (bits & 0xFF);

        return new Color(red, green, blue);
    }
}
