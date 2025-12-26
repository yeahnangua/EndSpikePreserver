package pers.xanadu.endspikepreserver.command;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import pers.xanadu.endspikepreserver.EndSpikePreserver;
import pers.xanadu.endspikepreserver.config.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class CommandHandler implements CommandExecutor, TabCompleter {

    private final EndSpikePreserver plugin;

    public CommandHandler(EndSpikePreserver plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("endspikepreserver.admin")) {
            sender.sendMessage("§cYou don't have permission to use this command.");
            return true;
        }

        if (args.length == 0) {
            showHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "save":
                handleSave(sender, args);
                break;
            case "restore":
                handleRestore(sender, args);
                break;
            case "reload":
                handleReload(sender);
                break;
            case "status":
                handleStatus(sender);
                break;
            case "clear":
                handleClear(sender, args);
                break;
            default:
                showHelp(sender);
                break;
        }

        return true;
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage("§6=== EndSpikePreserver Commands ===");
        sender.sendMessage("§e/esp save [world] §7- Save current end structure");
        sender.sendMessage("§e/esp restore [world] §7- Restore saved structure");
        sender.sendMessage("§e/esp clear [world] §7- Clear vanilla spikes only");
        sender.sendMessage("§e/esp reload §7- Reload configuration");
        sender.sendMessage("§e/esp status §7- Show saved structures status");
    }

    private void handleSave(CommandSender sender, String[] args) {
        World world = getTargetWorld(sender, args, 1);
        if (world == null) return;

        if (world.getEnvironment() != World.Environment.THE_END) {
            sender.sendMessage("§cWorld '" + world.getName() + "' is not an End world!");
            return;
        }

        sender.sendMessage("§eSaving structure for world: " + world.getName() + "...");

        Location center = plugin.getStructureManager().getExitPortalLocation(world);
        boolean success = plugin.getStructureManager().saveStructure(world, center);

        if (success) {
            sender.sendMessage("§aStructure saved successfully!");
        } else {
            sender.sendMessage("§cFailed to save structure. Check console for details.");
        }
    }

    private void handleRestore(CommandSender sender, String[] args) {
        World world = getTargetWorld(sender, args, 1);
        if (world == null) return;

        if (world.getEnvironment() != World.Environment.THE_END) {
            sender.sendMessage("§cWorld '" + world.getName() + "' is not an End world!");
            return;
        }

        if (!plugin.getStructureManager().hasSavedStructure(world.getName())) {
            sender.sendMessage("§cNo saved structure found for world: " + world.getName());
            return;
        }

        sender.sendMessage("§eRestoring structure for world: " + world.getName() + "...");

        Location center = plugin.getStructureManager().getExitPortalLocation(world);
        boolean success = plugin.getStructureManager().restoreStructure(world, center);

        if (success) {
            sender.sendMessage("§aStructure restored successfully!");
        } else {
            sender.sendMessage("§cFailed to restore structure. Check console for details.");
        }
    }

    private void handleClear(CommandSender sender, String[] args) {
        World world = getTargetWorld(sender, args, 1);
        if (world == null) return;

        if (world.getEnvironment() != World.Environment.THE_END) {
            sender.sendMessage("§cWorld '" + world.getName() + "' is not an End world!");
            return;
        }

        sender.sendMessage("§eClearing vanilla spikes in world: " + world.getName() + "...");
        plugin.getStructureManager().clearVanillaSpikes(world);
        sender.sendMessage("§aVanilla spikes cleared!");
    }

    private void handleReload(CommandSender sender) {
        Config.load(plugin);
        sender.sendMessage("§aConfiguration reloaded!");
    }

    private void handleStatus(CommandSender sender) {
        sender.sendMessage("§6=== EndSpikePreserver Status ===");
        sender.sendMessage("§eEnabled worlds: §f" + Config.enabledWorlds);
        sender.sendMessage("§eSave radius: §f" + Config.saveRadius);
        sender.sendMessage("§eRestore delay: §f" + Config.restoreDelay + " ticks");
        sender.sendMessage("§eAuto-save on first kill: §f" + Config.autoSaveOnFirstKill);
        sender.sendMessage("§eDebug mode: §f" + Config.debug);

        sender.sendMessage("§6Saved structures:");
        boolean foundAny = false;
        for (String worldName : Config.enabledWorlds) {
            boolean hasSaved = plugin.getStructureManager().hasSavedStructure(worldName);
            String status = hasSaved ? "§a[SAVED]" : "§c[NOT SAVED]";
            sender.sendMessage("  §7- " + worldName + " " + status);
            foundAny = true;
        }
        if (!foundAny) {
            sender.sendMessage("  §7(no enabled worlds)");
        }
    }

    private World getTargetWorld(CommandSender sender, String[] args, int index) {
        World world = null;

        if (args.length > index) {
            world = Bukkit.getWorld(args[index]);
            if (world == null) {
                sender.sendMessage("§cWorld '" + args[index] + "' not found!");
                return null;
            }
        } else if (sender instanceof Player) {
            world = ((Player) sender).getWorld();
        } else {
            sender.sendMessage("§cPlease specify a world name.");
            return null;
        }

        return world;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("endspikepreserver.admin")) {
            return new ArrayList<>();
        }

        if (args.length == 1) {
            return Arrays.asList("save", "restore", "clear", "reload", "status").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("save") ||
                args[0].equalsIgnoreCase("restore") ||
                args[0].equalsIgnoreCase("clear"))) {
            return Bukkit.getWorlds().stream()
                    .filter(w -> w.getEnvironment() == World.Environment.THE_END)
                    .map(World::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }

        return new ArrayList<>();
    }
}
