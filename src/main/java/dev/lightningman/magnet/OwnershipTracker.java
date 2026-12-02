package dev.lightningman.magnet;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

public final class OwnershipTracker implements Listener {

    private final MagnetAddon plugin;
    private final NamespacedKey keyOwner;

    private UUID pendingKiller;
    private Location pendingDeathLoc;

    public OwnershipTracker(MagnetAddon plugin) {
        this.plugin = plugin;
        this.keyOwner = new NamespacedKey(plugin, "owner");
    }

    public boolean canAttract(Player player, Item item, MagnetSettings magnet) {
        if (!magnet.ownItemsOnly()) return true;

        UUID id = player.getUniqueId();
        String owner = item.getPersistentDataContainer().get(keyOwner, PersistentDataType.STRING);
        if (id.toString().equals(owner)) return true;

        if (id.equals(item.getOwner())) return true;

        return magnet.attractThrownItems() && id.equals(item.getThrower());
    }

    private void tag(Item item, UUID owner) {
        item.getPersistentDataContainer().set(keyOwner, PersistentDataType.STRING, owner.toString());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockDrop(BlockDropItemEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        for (Item item : event.getItems()) tag(item, id);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        // your own death drops count as yours
        Player owner = event.getEntity() instanceof Player p ? p : event.getEntity().getKiller();
        if (owner == null) return;
        pendingKiller = owner.getUniqueId();
        pendingDeathLoc = event.getEntity().getLocation();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            // drops spawn the same tick, clear it after
            pendingKiller = null;
            pendingDeathLoc = null;
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (pendingKiller == null || pendingDeathLoc == null) return;
        Location loc = event.getLocation();
        if (loc.getWorld() != pendingDeathLoc.getWorld()) return;
        if (loc.distanceSquared(pendingDeathLoc) <= 9.0) {
            tag(event.getEntity(), pendingKiller);
        }
    }
}
