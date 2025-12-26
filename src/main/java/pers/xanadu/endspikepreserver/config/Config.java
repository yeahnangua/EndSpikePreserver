package pers.xanadu.endspikepreserver.config;

import org.bukkit.configuration.file.FileConfiguration;
import pers.xanadu.endspikepreserver.EndSpikePreserver;

import java.util.List;

public class Config {

    public static List<String> enabledWorlds;
    public static int saveRadius;
    public static int saveMinY;
    public static int saveMaxY;
    public static int restoreDelay;
    public static boolean autoSaveOnFirstKill;
    public static boolean debug;

    public static void load(EndSpikePreserver plugin) {
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        enabledWorlds = config.getStringList("enabled-worlds");
        saveRadius = config.getInt("save-region.radius", 80);
        saveMinY = config.getInt("save-region.min-y", 0);
        saveMaxY = config.getInt("save-region.max-y", 128);
        restoreDelay = config.getInt("restore-delay", 200);
        autoSaveOnFirstKill = config.getBoolean("auto-save-on-first-kill", true);
        debug = config.getBoolean("debug", false);

        if (debug) {
            plugin.getLogger().info("Config loaded:");
            plugin.getLogger().info("  enabled-worlds: " + enabledWorlds);
            plugin.getLogger().info("  save-region.radius: " + saveRadius);
            plugin.getLogger().info("  save-region.min-y: " + saveMinY);
            plugin.getLogger().info("  save-region.max-y: " + saveMaxY);
            plugin.getLogger().info("  restore-delay: " + restoreDelay);
            plugin.getLogger().info("  auto-save-on-first-kill: " + autoSaveOnFirstKill);
        }
    }
}
