package org.lushplugins.bluemapbreadcrumbs;

import de.bluecolored.bluemap.api.BlueMapAPI;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.lushplugins.bluemapbreadcrumbs.listener.PlayerListener;
import org.lushplugins.bluemapbreadcrumbs.locations.LocationCollectionTask;
import org.lushplugins.bluemapbreadcrumbs.locations.LocationsCache;
import org.lushplugins.bluemapbreadcrumbs.config.ConfigManager;
import org.lushplugins.bluemapbreadcrumbs.markers.BreadcrumbMarkers;
import org.lushplugins.bluemapbreadcrumbs.web.WebSettings;

public final class BlueMapBreadcrumbs extends JavaPlugin {
    private static BlueMapBreadcrumbs plugin;

    private LocationsCache locationsCache;
    private ConfigManager configManager;
    private BukkitTask collectionTask;

    @Override
    public void onLoad() {
        plugin = this;

        this.locationsCache = new LocationsCache();
        BlueMapAPI.onEnable(api -> {
            WebSettings.install(api.getWebApp(), this);
            api.getMaps().forEach(map -> map.getMarkerSets().put(BreadcrumbMarkers.MARKER_SET_ID, BreadcrumbMarkers.newMarkerSet()));
        });
    }

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager();
        this.configManager.reload();

        getServer().getPluginManager().registerEvents(new PlayerListener(), this);
    }

    public LocationsCache getLocationsCache() {
        return locationsCache;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public void reloadCollectionTask() {
        if (collectionTask != null) {
            collectionTask.cancel();
        }

        collectionTask = new LocationCollectionTask().runTaskTimer(this, 0, configManager.getTrackingFrequency() * 20L);
    }

    public static BlueMapBreadcrumbs getInstance() {
        return plugin;
    }
}
