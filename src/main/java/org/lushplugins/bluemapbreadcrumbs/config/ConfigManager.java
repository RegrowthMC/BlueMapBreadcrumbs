package org.lushplugins.bluemapbreadcrumbs.config;

import de.bluecolored.bluemap.api.BlueMapAPI;
import org.bukkit.GameMode;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.lushplugins.bluemapbreadcrumbs.BlueMapBreadcrumbs;

import java.util.EnumSet;
import java.util.stream.Collectors;

public class ConfigManager {
    private EnumSet<GameMode> hiddenGameModes;
    private boolean hideInvisible;
    private boolean hideSneaking;
    private int trackingFrequency;
    private int trackingDuration;

    public ConfigManager() {
        BlueMapBreadcrumbs.getInstance().saveDefaultConfig();
    }

    public void reload() {
        BlueMapBreadcrumbs.getInstance().reloadConfig();
        FileConfiguration config = BlueMapBreadcrumbs.getInstance().getConfig();

        this.hiddenGameModes = config.getStringList("hidden-game-modes").stream()
            .map(rawGameMode -> GameMode.valueOf(rawGameMode.toUpperCase()))
            .collect(Collectors.toCollection(() -> EnumSet.noneOf(GameMode.class)));
        this.hideInvisible = config.getBoolean("hide-invisible");
        this.hideSneaking = config.getBoolean("hide-sneaking");

        this.trackingFrequency = config.getInt("tracking.frequency");
        this.trackingDuration = config.getInt("tracking.duration");

        BlueMapBreadcrumbs.getInstance().getLocationsCache().clear();
        BlueMapBreadcrumbs.getInstance().reloadCollectionTask();
    }

    public EnumSet<GameMode> getHiddenGameModes() {
        return hiddenGameModes;
    }

    public boolean shouldHideInvisible() {
        return hideInvisible;
    }

    public boolean shouldHideSneaking() {
        return hideSneaking;
    }

    public boolean shouldHidePlayer(Player player) {
        if (hideSneaking && player.isSneaking()) {
            return true;
        }

        if (hideInvisible && player.isInvisible()) {
            return true;
        }

        return getHiddenGameModes().contains(player.getGameMode())
            || BlueMapAPI.getInstance()
                .map(api -> !api.getWebApp().getPlayerVisibility(player.getUniqueId()))
                .orElse(false);
    }

    public int getTrackingFrequency() {
        return trackingFrequency;
    }

    public int getTrackingDuration() {
        return trackingDuration;
    }
}
