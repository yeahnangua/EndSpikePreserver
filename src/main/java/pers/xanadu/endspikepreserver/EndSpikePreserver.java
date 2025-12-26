package pers.xanadu.endspikepreserver;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import pers.xanadu.endspikepreserver.command.CommandHandler;
import pers.xanadu.endspikepreserver.config.Config;
import pers.xanadu.endspikepreserver.listener.DragonListener;
import pers.xanadu.endspikepreserver.manager.StructureManager;

public class EndSpikePreserver extends JavaPlugin {

    private static EndSpikePreserver instance;
    private StructureManager structureManager;
    private boolean worldEditEnabled = false;

    @Override
    public void onEnable() {
        instance = this;

        // Check WorldEdit dependency
        if (Bukkit.getPluginManager().getPlugin("WorldEdit") == null) {
            getLogger().severe("WorldEdit not found! This plugin requires WorldEdit to function.");
            getLogger().severe("Please install WorldEdit and restart the server.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        worldEditEnabled = true;

        // Load config
        saveDefaultConfig();
        Config.load(this);

        // Initialize structure manager
        structureManager = new StructureManager(this);

        // Register listeners
        Bukkit.getPluginManager().registerEvents(new DragonListener(this), this);

        // Register commands
        CommandHandler commandHandler = new CommandHandler(this);
        getCommand("esp").setExecutor(commandHandler);
        getCommand("esp").setTabCompleter(commandHandler);

        getLogger().info("EndSpikePreserver enabled! Using WorldEdit for structure management.");
    }

    @Override
    public void onDisable() {
        getLogger().info("EndSpikePreserver disabled.");
    }

    public static EndSpikePreserver getInstance() {
        return instance;
    }

    public StructureManager getStructureManager() {
        return structureManager;
    }

    public boolean isWorldEditEnabled() {
        return worldEditEnabled;
    }
}
