package org.lushplugins.bluemapbreadcrumbs.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.lushplugins.bluemapbreadcrumbs.BlueMapBreadcrumbs;

public class PlayerListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        switch (event.getCause()) {
            case ENDER_PEARL, CONSUMABLE_EFFECT, DISMOUNT, EXIT_BED -> {}
            default -> BlueMapBreadcrumbs.getInstance().getLocationsCache().invalidate(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChangeGameMode(PlayerGameModeChangeEvent event) {
        if (BlueMapBreadcrumbs.getInstance().getConfigManager().getHiddenGameModes().contains(event.getNewGameMode())) {
            BlueMapBreadcrumbs.getInstance().getLocationsCache().invalidate(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChangeInvisible(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        PotionEffect effect = event.getNewEffect();
        if (effect == null || effect.getType() != PotionEffectType.INVISIBILITY) {
            return;
        }

        if (BlueMapBreadcrumbs.getInstance().getConfigManager().shouldHideInvisible()) {
            BlueMapBreadcrumbs.getInstance().getLocationsCache().invalidate(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerSneak(PlayerToggleSneakEvent event) {
        if (BlueMapBreadcrumbs.getInstance().getConfigManager().shouldHideSneaking() && event.isSneaking()) {
            BlueMapBreadcrumbs.getInstance().getLocationsCache().invalidate(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onPlayerChangeWorld(PlayerChangedWorldEvent event) {
        BlueMapBreadcrumbs.getInstance().getLocationsCache().invalidate(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerLeave(PlayerQuitEvent event) {
        BlueMapBreadcrumbs.getInstance().getLocationsCache().invalidate(event.getPlayer().getUniqueId());
    }
}
