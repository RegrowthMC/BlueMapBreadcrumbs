package org.lushplugins.bluemapbreadcrumbs.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.lushplugins.bluemapbreadcrumbs.BlueMapBreadcrumbs;

public class ConfigManager {
    private int trackingFrequency;
    private int trackingDuration;

    public ConfigManager() {
        BlueMapBreadcrumbs.getInstance().saveDefaultConfig();
    }

    public void reload() {
        BlueMapBreadcrumbs.getInstance().reloadConfig();
        FileConfiguration config = BlueMapBreadcrumbs.getInstance().getConfig();

        this.trackingFrequency = config.getInt("tracking.frequency");
        this.trackingDuration = config.getInt("tracking.duration");

        BlueMapBreadcrumbs.getInstance().getLocationsCache().clear();
        BlueMapBreadcrumbs.getInstance().reloadCollectionTask();
    }

    public int getTrackingFrequency() {
        return trackingFrequency;
    }

    public int getTrackingDuration() {
        return trackingDuration;
    }
}
