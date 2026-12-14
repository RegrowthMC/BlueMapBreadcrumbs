package org.lushplugins.bluemapbreadcrumbs.markers;

import de.bluecolored.bluemap.api.BlueMapAPI;
import de.bluecolored.bluemap.api.markers.MarkerSet;

import java.util.UUID;

public class BreadcrumbMarkers {
    public static final String MARKER_SET_ID = "breadcrumbs";

    public static MarkerSet newMarkerSet() {
        return MarkerSet.builder()
            .label("Breadcrumbs")
            .defaultHidden(false)
            .toggleable(true)
            .sorting(1000)
            .build();
    }

    public static void removeBreadcrumbsFor(UUID uuid) {
        String uuidString = uuid.toString();
        BlueMapAPI.getInstance().ifPresent(api -> api.getMaps().forEach(map -> {
            MarkerSet markers = map.getMarkerSets().get(MARKER_SET_ID);
            if (markers != null) {
                markers.remove(uuidString);
            }
        }));
    }
}
