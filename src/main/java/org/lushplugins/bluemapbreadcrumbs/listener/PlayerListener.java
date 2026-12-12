package org.lushplugins.bluemapbreadcrumbs.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.lushplugins.bluemapbreadcrumbs.BlueMapBreadcrumbs;

public class PlayerListener implements Listener {

    @EventHandler
    public void onPlayerChangeWorld(PlayerChangedWorldEvent event) {
        BlueMapBreadcrumbs.getInstance().getLocationsCache().invalidate(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerLeave(PlayerQuitEvent event) {
        BlueMapBreadcrumbs.getInstance().getLocationsCache().invalidate(event.getPlayer().getUniqueId());
    }
}
