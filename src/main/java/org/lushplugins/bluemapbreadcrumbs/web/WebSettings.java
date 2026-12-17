package org.lushplugins.bluemapbreadcrumbs.web;

import de.bluecolored.bluemap.api.WebApp;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.logging.Level;

public final class WebSettings {
    private WebSettings() {}

    public static void install(WebApp web, JavaPlugin plugin) {
        String directory = "assets/bluemap-breadcrumbs/";
        try {
            Path target = web.getWebRoot().resolve(directory);
            Files.createDirectories(target);
            for (String name : new String[]{"viewer.js", "viewer.css"}) {
                try (InputStream resource = plugin.getResource("web/" + name)) {
                    if (resource == null) throw new IOException("Missing web resource: " + name);
                    Files.copy(resource, target.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            web.registerScript(directory + "viewer.js");
            web.registerStyle(directory + "viewer.css");
        } catch (IOException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not install breadcrumb viewer settings; normal trails remain available", ex);
        }
    }
}
