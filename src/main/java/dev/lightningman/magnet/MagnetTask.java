package dev.lightningman.magnet;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

public final class MagnetTask extends BukkitRunnable {

    private final MagnetAddon plugin;

    public MagnetTask(MagnetAddon plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) continue;
            if (!player.hasPermission("magnet.use")) continue;

            PlayerStore.State state = plugin.store().get(player);
            if (!state.enabled) continue;

            MagnetAddon.MagnetHit hit = plugin.findMagnet(player.getInventory());
            if (hit == null) continue;
            MagnetSettings magnet = hit.settings();

            double radius = magnet.radius();
            double radiusSq = radius * radius;
            Location body = player.getLocation().add(0, 0.5, 0);
            Location feet = player.getLocation();

            // TODO: pull xp orbs too?
            for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
                if (!(entity instanceof Item item) || !item.isValid()) continue;

                Location loc = item.getLocation();
                if (loc.distanceSquared(body) > radiusSq) continue;

                ItemStack stack = item.getItemStack();
                if (magnet.whitelist() && !plugin.store().allows(state, stack)) continue;
                if (!plugin.ownership().canAttract(player, item, magnet)) continue;

                // full inventory -> pile them under the player instead
                boolean fits = canFit(player.getInventory(), stack);
                Location target = fits ? body : feet;
                Vector dir = target.toVector().subtract(loc.toVector());
                if (!fits) {
                    if (Math.hypot(dir.getX(), dir.getZ()) < 0.4) continue;
                    dir.setY(Math.max(dir.getY(), 0));
                }
                double dist = dir.length();
                if (dist < 0.25) continue;
                double v = Math.min(magnet.pullSpeed(), dist * 0.35 + 0.1);
                item.setVelocity(dir.multiply(v / dist));
            }
        }
    }

    private static boolean canFit(PlayerInventory inv, ItemStack incoming) {
        for (ItemStack s : inv.getStorageContents()) {
            if (s == null || s.getType().isAir()) return true;
            if (s.isSimilar(incoming) && s.getAmount() < s.getMaxStackSize()) return true;
        }
        return false;
    }
}
