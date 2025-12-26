package pers.xanadu.endspikepreserver.manager;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.*;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operation;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.session.ClipboardHolder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import pers.xanadu.endspikepreserver.EndSpikePreserver;
import pers.xanadu.endspikepreserver.config.Config;
import pers.xanadu.endspikepreserver.util.VanillaSpikeLocations;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StructureManager {

    private final EndSpikePreserver plugin;
    private final File structuresFolder;
    private final Set<String> savedWorlds = new HashSet<>();

    public StructureManager(EndSpikePreserver plugin) {
        this.plugin = plugin;
        this.structuresFolder = new File(plugin.getDataFolder(), "structures");
        if (!structuresFolder.exists()) {
            structuresFolder.mkdirs();
        }
        // Load list of worlds that have saved structures
        loadSavedWorldsList();
    }

    private void loadSavedWorldsList() {
        File[] files = structuresFolder.listFiles((dir, name) -> name.endsWith(".schem"));
        if (files != null) {
            for (File file : files) {
                String worldName = file.getName().replace(".schem", "");
                savedWorlds.add(worldName);
            }
        }
        if (Config.debug) {
            plugin.getLogger().info("Found saved structures for worlds: " + savedWorlds);
        }
    }

    /**
     * Check if a world has a saved structure.
     */
    public boolean hasSavedStructure(String worldName) {
        return savedWorlds.contains(worldName);
    }

    /**
     * Get the schematic file for a world.
     */
    private File getSchematicFile(String worldName) {
        return new File(structuresFolder, worldName + ".schem");
    }

    /**
     * Get the crystal data file for a world.
     */
    private File getCrystalFile(String worldName) {
        return new File(structuresFolder, worldName + "_crystals.yml");
    }

    /**
     * Save the end island structure for a world.
     * Only saves blocks, not entities (to avoid copying the Ender Dragon).
     * End Crystals are saved separately to a YAML file.
     *
     * @param world The world to save
     * @param center The center location (usually the exit portal)
     * @return true if save was successful
     */
    public boolean saveStructure(World world, Location center) {
        if (Config.debug) {
            plugin.getLogger().info("Saving structure for world: " + world.getName());
        }

        try {
            com.sk89q.worldedit.world.World weWorld = BukkitAdapter.adapt(world);

            // Define the region to copy
            int radius = Config.saveRadius;
            int minY = Config.saveMinY;
            int maxY = Config.saveMaxY;

            BlockVector3 min = BlockVector3.at(center.getBlockX() - radius, minY, center.getBlockZ() - radius);
            BlockVector3 max = BlockVector3.at(center.getBlockX() + radius, maxY, center.getBlockZ() + radius);
            CuboidRegion region = new CuboidRegion(weWorld, min, max);

            // Create clipboard
            BlockArrayClipboard clipboard = new BlockArrayClipboard(region);
            clipboard.setOrigin(BlockVector3.at(center.getBlockX(), center.getBlockY(), center.getBlockZ()));

            // Copy blocks ONLY (no entities - this avoids copying the Ender Dragon!)
            try (EditSession editSession = WorldEdit.getInstance().newEditSession(weWorld)) {
                ForwardExtentCopy copy = new ForwardExtentCopy(
                        editSession, region, clipboard, min
                );
                copy.setCopyingEntities(false);  // Don't copy entities!
                copy.setCopyingBiomes(false);
                Operations.complete(copy);
            }

            // Save schematic to file
            File schematicFile = getSchematicFile(world.getName());
            try (ClipboardWriter writer = BuiltInClipboardFormat.SPONGE_SCHEMATIC.getWriter(new FileOutputStream(schematicFile))) {
                writer.write(clipboard);
            }

            // Save End Crystal positions separately
            saveCrystalPositions(world, center, radius);

            savedWorlds.add(world.getName());
            plugin.getLogger().info("Structure saved for world: " + world.getName() + " (" + schematicFile.getName() + ")");
            return true;

        } catch (WorldEditException | IOException e) {
            plugin.getLogger().severe("Failed to save structure for world " + world.getName() + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Save End Crystal positions to a YAML file.
     */
    private void saveCrystalPositions(World world, Location center, int radius) {
        List<String> crystalPositions = new ArrayList<>();

        // Find all End Crystals in the region
        for (Entity entity : world.getEntities()) {
            if (entity.getType() != EntityType.ENDER_CRYSTAL) continue;

            Location loc = entity.getLocation();
            // Check if within save radius
            double dx = loc.getX() - center.getX();
            double dz = loc.getZ() - center.getZ();
            if (dx * dx + dz * dz <= radius * radius) {
                EnderCrystal crystal = (EnderCrystal) entity;
                // Save position and whether it shows bottom
                String posData = loc.getX() + "," + loc.getY() + "," + loc.getZ() + "," + crystal.isShowingBottom();
                crystalPositions.add(posData);
                if (Config.debug) {
                    plugin.getLogger().info("Saved crystal at: " + loc.getX() + ", " + loc.getY() + ", " + loc.getZ());
                }
            }
        }

        // Save to YAML file
        File crystalFile = getCrystalFile(world.getName());
        YamlConfiguration config = new YamlConfiguration();
        config.set("crystals", crystalPositions);
        try {
            config.save(crystalFile);
            plugin.getLogger().info("Saved " + crystalPositions.size() + " End Crystal positions");
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save crystal positions: " + e.getMessage());
        }
    }

    /**
     * Load and spawn End Crystals from saved data.
     */
    private void restoreCrystals(World world) {
        File crystalFile = getCrystalFile(world.getName());
        if (!crystalFile.exists()) {
            if (Config.debug) {
                plugin.getLogger().info("No crystal data file found for world: " + world.getName());
            }
            return;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(crystalFile);
        List<String> crystalPositions = config.getStringList("crystals");

        int count = 0;
        for (String posData : crystalPositions) {
            try {
                String[] parts = posData.split(",");
                double x = Double.parseDouble(parts[0]);
                double y = Double.parseDouble(parts[1]);
                double z = Double.parseDouble(parts[2]);
                boolean showBottom = parts.length > 3 && Boolean.parseBoolean(parts[3]);

                Location loc = new Location(world, x, y, z);
                EnderCrystal crystal = (EnderCrystal) world.spawnEntity(loc, EntityType.ENDER_CRYSTAL);
                crystal.setShowingBottom(showBottom);
                count++;

                if (Config.debug) {
                    plugin.getLogger().info("Restored crystal at: " + x + ", " + y + ", " + z);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Failed to restore crystal from data: " + posData);
            }
        }

        plugin.getLogger().info("Restored " + count + " End Crystals");
    }

    /**
     * Restore the saved structure for a world.
     *
     * @param world The world to restore
     * @param center The center location (usually the exit portal)
     * @return true if restore was successful
     */
    public boolean restoreStructure(World world, Location center) {
        if (!hasSavedStructure(world.getName())) {
            plugin.getLogger().warning("No saved structure found for world: " + world.getName());
            return false;
        }

        if (Config.debug) {
            plugin.getLogger().info("Restoring structure for world: " + world.getName());
        }

        try {
            // First, clear vanilla spikes and crystals
            clearVanillaSpikes(world);

            // Clear ALL End Crystals in the save region (vanilla places them during respawn)
            clearAllCrystalsInRegion(world, center, Config.saveRadius);

            // Load the schematic
            File schematicFile = getSchematicFile(world.getName());
            ClipboardFormat format = ClipboardFormats.findByFile(schematicFile);
            if (format == null) {
                plugin.getLogger().severe("Unknown schematic format for file: " + schematicFile.getName());
                return false;
            }

            Clipboard clipboard;
            try (ClipboardReader reader = format.getReader(new FileInputStream(schematicFile))) {
                clipboard = reader.read();
            }

            // Paste the structure (blocks only, no entities)
            com.sk89q.worldedit.world.World weWorld = BukkitAdapter.adapt(world);
            try (EditSession editSession = WorldEdit.getInstance().newEditSession(weWorld)) {
                Operation operation = new ClipboardHolder(clipboard)
                        .createPaste(editSession)
                        .to(BlockVector3.at(center.getBlockX(), center.getBlockY(), center.getBlockZ()))
                        .copyEntities(false)  // Don't paste entities from schematic
                        .copyBiomes(false)
                        .ignoreAirBlocks(false)
                        .build();
                Operations.complete(operation);
            }

            // Restore End Crystals from saved positions
            restoreCrystals(world);

            plugin.getLogger().info("Structure restored for world: " + world.getName());
            return true;

        } catch (WorldEditException | IOException e) {
            plugin.getLogger().severe("Failed to restore structure for world " + world.getName() + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Clear vanilla End spikes and their crystals.
     *
     * @param world The world to clear spikes in
     */
    public void clearVanillaSpikes(World world) {
        if (Config.debug) {
            plugin.getLogger().info("Clearing vanilla spikes in world: " + world.getName());
        }

        for (int i = 0; i < VanillaSpikeLocations.getSpikeCount(); i++) {
            int centerX = VanillaSpikeLocations.getCenterX(i);
            int centerZ = VanillaSpikeLocations.getCenterZ(i);
            int radius = VanillaSpikeLocations.getRadius(i);
            int height = VanillaSpikeLocations.getHeight(i);
            boolean hasCage = VanillaSpikeLocations.hasCage(i);

            // Clear the obsidian pillar
            for (int x = centerX - radius; x <= centerX + radius; x++) {
                for (int z = centerZ - radius; z <= centerZ + radius; z++) {
                    // Check if within circular radius
                    int dx = x - centerX;
                    int dz = z - centerZ;
                    if (dx * dx + dz * dz <= radius * radius) {
                        for (int y = 0; y <= height + 1; y++) {
                            Block block = world.getBlockAt(x, y, z);
                            if (block.getType() == Material.OBSIDIAN || block.getType() == Material.BEDROCK) {
                                block.setType(Material.AIR);
                            }
                        }
                    }
                }
            }

            // Clear iron bar cage if present
            if (hasCage) {
                for (int x = centerX - radius - 2; x <= centerX + radius + 2; x++) {
                    for (int z = centerZ - radius - 2; z <= centerZ + radius + 2; z++) {
                        for (int y = height - 2; y <= height + 3; y++) {
                            Block block = world.getBlockAt(x, y, z);
                            if (block.getType() == Material.IRON_BARS) {
                                block.setType(Material.AIR);
                            }
                        }
                    }
                }
            }

            // Remove vanilla End Crystal at the top of this spike
            Location crystalLoc = new Location(world, centerX + 0.5, height + 1, centerZ + 0.5);
            for (Entity entity : world.getNearbyEntities(crystalLoc, 2, 3, 2)) {
                if (entity.getType() == EntityType.ENDER_CRYSTAL) {
                    entity.remove();
                    if (Config.debug) {
                        plugin.getLogger().info("Removed vanilla End Crystal at spike " + i);
                    }
                }
            }
        }

        if (Config.debug) {
            plugin.getLogger().info("Vanilla spikes cleared");
        }
    }

    /**
     * Clear all End Crystals in a region.
     * This removes crystals placed by vanilla during dragon respawn.
     *
     * @param world The world
     * @param center The center location
     * @param radius The radius to clear
     */
    private void clearAllCrystalsInRegion(World world, Location center, int radius) {
        int count = 0;
        for (Entity entity : world.getEntities()) {
            if (entity.getType() != EntityType.ENDER_CRYSTAL) continue;

            Location loc = entity.getLocation();
            double dx = loc.getX() - center.getX();
            double dz = loc.getZ() - center.getZ();
            if (dx * dx + dz * dz <= radius * radius) {
                entity.remove();
                count++;
            }
        }

        if (Config.debug || count > 0) {
            plugin.getLogger().info("Cleared " + count + " End Crystals from region");
        }
    }

    /**
     * Get the exit portal location for a world.
     */
    public Location getExitPortalLocation(World world) {
        // The exit portal is always at (0, ~64, 0) in the End
        // Try to find the actual portal by looking for bedrock
        for (int y = 50; y < 80; y++) {
            Block block = world.getBlockAt(0, y, 0);
            if (block.getType() == Material.BEDROCK) {
                return new Location(world, 0, y, 0);
            }
        }
        // Default fallback
        return new Location(world, 0, 64, 0);
    }
}
