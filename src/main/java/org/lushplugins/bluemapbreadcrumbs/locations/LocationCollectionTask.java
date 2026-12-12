package org.lushplugins.bluemapbreadcrumbs.locations;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.lushplugins.bluemapbreadcrumbs.BlueMapBreadcrumbs;

public class LocationCollectionTask extends BukkitRunnable {

    @Override
    public void run() {
        LocationsCache cache = BlueMapBreadcrumbs.getInstance().getLocationsCache();
        for (Player player : Bukkit.getOnlinePlayers()) {
            cache.put(player.getUniqueId(), player.getLocation());
        }
    }
}
