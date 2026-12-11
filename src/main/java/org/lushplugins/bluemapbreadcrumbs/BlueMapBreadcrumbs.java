package org.lushplugins.bluemapbreadcrumbs;

import org.bukkit.plugin.java.JavaPlugin;

public final class BlueMapBreadcrumbs extends JavaPlugin {
    private static BlueMapBreadcrumbs plugin;

    @Override
    public void onLoad() {
        plugin = this;
    }

    @Override
    public void onEnable() {
        // Enable implementation
    }

    @Override
    public void onDisable() {
        // Disable implementation
    }

    public static BlueMapBreadcrumbs getInstance() {
        return plugin;
    }
}
