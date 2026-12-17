package org.lushplugins.bluemapbreadcrumbs;

import de.bluecolored.bluemap.api.BlueMapAPI;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.lushplugins.bluemapbreadcrumbs.listener.PlayerListener;
import org.lushplugins.bluemapbreadcrumbs.locations.LocationCollectionTask;
import org.lushplugins.bluemapbreadcrumbs.locations.LocationsCache;
import org.lushplugins.bluemapbreadcrumbs.config.ConfigManager;
import org.lushplugins.bluemapbreadcrumbs.markers.BreadcrumbMarkers;

import java.util.function.Consumer;

public final class BlueMapBreadcrumbs extends JavaPlugin {
    private static BlueMapBreadcrumbs plugin;

    private LocationsCache locationsCache;
    private ConfigManager configManager;
    private BukkitTask collectionTask;
    private final Consumer<BlueMapAPI> blueMapEnableListener = this::initializeMarkerSets;

    @Override
    public void onLoad() {
        plugin = this;

        this.locationsCache = new LocationsCache();
    }

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager();
        this.configManager.reload();

        getServer().getPluginManager().registerEvents(new PlayerListener(), this);
        BlueMapAPI.onEnable(blueMapEnableListener);
    }

    @Override
    public synchronized void onDisable() {
        BlueMapAPI.unregisterListener(blueMapEnableListener);
        locationsCache.clear();
        BlueMapAPI.getInstance().ifPresent(api -> api.getMaps().forEach(map ->
            map.getMarkerSets().remove(BreadcrumbMarkers.MARKER_SET_ID)));
    }

    private synchronized void initializeMarkerSets(BlueMapAPI api) {
        // A reload may already have copied this listener before it was unregistered.
        if (!isEnabled()) {
            return;
        }

        api.getMaps().forEach(map -> map.getMarkerSets().put(BreadcrumbMarkers.MARKER_SET_ID, BreadcrumbMarkers.newMarkerSet()));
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
