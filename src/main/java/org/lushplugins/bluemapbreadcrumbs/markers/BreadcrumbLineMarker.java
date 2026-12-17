package org.lushplugins.bluemapbreadcrumbs.markers;

import de.bluecolored.bluemap.api.markers.LineMarker;
import de.bluecolored.bluemap.api.math.Line;
import org.lushplugins.bluemapbreadcrumbs.locations.LocationsCache;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** A normal line for older viewers, with ages used only to shorten its displayed history. */
public final class BreadcrumbLineMarker extends LineMarker {
    private static final String EPOCH = UUID.randomUUID().toString();
    private static final java.util.concurrent.atomic.AtomicLong FRAME = new java.util.concurrent.atomic.AtomicLong();
    private final History breadcrumbs;

    public BreadcrumbLineMarker(String label, Line line, List<LocationsCache.Locations.Sample> samples, int retentionSeconds) {
        super(label, line);
        long now = System.nanoTime();
        long[] ages = samples.stream().mapToLong(sample ->
            Math.max(0, TimeUnit.NANOSECONDS.toMillis(now - sample.collectedNanos()))).toArray();
        this.breadcrumbs = new History(1, EPOCH, FRAME.incrementAndGet(), retentionSeconds, ages);
    }

    private record History(int schema, String epoch, long frame, int retentionSeconds, long[] agesMillis) {}
}
