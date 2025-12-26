package pers.xanadu.endspikepreserver.listener;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.boss.DragonBattle;
import org.bukkit.entity.EnderDragon;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import pers.xanadu.endspikepreserver.EndSpikePreserver;
import pers.xanadu.endspikepreserver.config.Config;

public class DragonListener implements Listener {

    private final EndSpikePreserver plugin;

    public DragonListener(EndSpikePreserver plugin) {
        this.plugin = plugin;
    }

    /**
     * Listen for dragon spawn events.
     * - First dragon: Save structure immediately (before players can damage it)
     * - Respawned dragon: Restore structure after vanilla spikes generate
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDragonSpawn(CreatureSpawnEvent event) {
        if (!(event.getEntity() instanceof EnderDragon)) return;
        if (event.isCancelled()) return;

        EnderDragon dragon = (EnderDragon) event.getEntity();
        World world = dragon.getWorld();

        // Check if this world is enabled
        if (!Config.enabledWorlds.contains(world.getName())) return;

        // Only handle natural spawns (SpawnReason.DEFAULT)
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.DEFAULT) {
            if (Config.debug) {
                plugin.getLogger().info("Dragon spawn reason: " + event.getSpawnReason() + ", ignoring.");
            }
            return;
        }

        DragonBattle battle = world.getEnderDragonBattle();
        if (battle == null) return;

        // Check if this is first dragon or respawn
        boolean isFirstDragon = !battle.hasBeenPreviouslyKilled();

        if (isFirstDragon) {
            // First dragon - save the pristine Terra structure immediately!
            if (plugin.getStructureManager().hasSavedStructure(world.getName())) {
                if (Config.debug) {
                    plugin.getLogger().info("Structure already saved for world: " + world.getName() + ", skipping.");
                }
                return;
            }

            if (!Config.autoSaveOnFirstKill) return;

            plugin.getLogger().info("First dragon spawned in " + world.getName() + " - saving Terra structure in 1 second...");

            // Save after 20 ticks (1 second) to ensure everything is loaded
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Location center = plugin.getStructureManager().getExitPortalLocation(world);
                boolean success = plugin.getStructureManager().saveStructure(world, center);
                if (success) {
                    plugin.getLogger().info("Terra structure saved for " + world.getName() + "! (before any player damage)");
                }
            }, 20L);

        } else {
            // Respawned dragon - restore the saved structure
            if (!plugin.getStructureManager().hasSavedStructure(world.getName())) {
                if (Config.debug) {
                    plugin.getLogger().info("No saved structure for world: " + world.getName() + ", cannot restore.");
                }
                return;
            }

            plugin.getLogger().info("Dragon respawned in " + world.getName() + " - will restore Terra structure in " + (Config.restoreDelay / 20) + " seconds...");

            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Location center = plugin.getStructureManager().getExitPortalLocation(world);
                boolean success = plugin.getStructureManager().restoreStructure(world, center);
                if (success) {
                    plugin.getLogger().info("Terra structure restored in " + world.getName() + "!");
                }
            }, Config.restoreDelay);
        }
    }
}
