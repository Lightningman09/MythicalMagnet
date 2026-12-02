package dev.lightningman.magnet;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class MagnetCommand implements TabExecutor {

    private final MagnetAddon plugin;

    public MagnetCommand(MagnetAddon plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        String sub = args.length == 0 ? "whitelist" : args[0].toLowerCase();

        if (sub.equals("reload")) {
            if (!sender.hasPermission("magnet.admin")) {
                sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                return true;
            }
            plugin.reload();
            sender.sendMessage(Component.text("MythicalMagnet reloaded. (Nexo item settings reload with /nexo reload)", NamedTextColor.GREEN));
            return true;
        }

        if (sub.equals("give")) {
            if (!sender.hasPermission("magnet.admin")) {
                sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                return true;
            }
            Player target = args.length >= 2 ? plugin.getServer().getPlayerExact(args[1])
                    : sender instanceof Player p ? p : null;
            if (target == null) {
                sender.sendMessage(Component.text("Usage: /magnet give <player>", NamedTextColor.RED));
                return true;
            }
            target.getInventory().addItem(plugin.createTestItem()).values()
                    .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));
            sender.sendMessage(Component.text("Gave a Mythical Magnet to " + target.getName() + ".", NamedTextColor.GREEN));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Players only.", NamedTextColor.RED));
            return true;
        }
        if (!player.hasPermission("magnet.use")) {
            player.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        MagnetAddon.MagnetHit hit = plugin.findMagnet(player.getInventory());
        if (hit == null) {
            player.sendMessage(plugin.message("no-magnet", null));
            return true;
        }

        switch (sub) {
            case "toggle" -> MagnetListener.toggle(plugin, player, hit.item());
            case "on", "enable" -> MagnetListener.setEnabled(plugin, player, hit.item(), true);
            case "off", "disable" -> MagnetListener.setEnabled(plugin, player, hit.item(), false);
            case "whitelist", "filter", "list" -> {
                if (!hit.settings().whitelist()) {
                    player.sendMessage(Component.text("This magnet has no whitelist.", NamedTextColor.RED));
                } else {
                    new FilterMenu(plugin, player, hit.item(), hit.settings()).open();
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(List.of("on", "off", "toggle", "whitelist"));
            if (sender.hasPermission("magnet.admin")) subs.addAll(List.of("give", "reload"));
            for (String s : subs) if (s.startsWith(args[0].toLowerCase())) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give") && sender.hasPermission("magnet.admin")) {
            for (Player p : plugin.getServer().getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) out.add(p.getName());
            }
        }
        return out;
    }
}
