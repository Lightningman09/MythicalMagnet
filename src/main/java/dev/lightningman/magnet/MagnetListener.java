package dev.lightningman.magnet;

import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class MagnetListener implements Listener {

    private final MagnetAddon plugin;

    public MagnetListener(MagnetAddon plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        MagnetSettings magnet = plugin.settings(item);
        if (magnet == null) return;

        // it's a hopper underneath, so never let it place
        event.setUseItemInHand(Event.Result.DENY);

        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();
        if (action == Action.RIGHT_CLICK_BLOCK && clicked != null
                // TODO: isInteractable is deprecated, find a better check
                && clicked.getType().isInteractable() && !player.isSneaking()) {
            return;
        }
        event.setUseInteractedBlock(Event.Result.DENY);

        // fires for both hands, only handle it once
        if (event.getHand() == EquipmentSlot.OFF_HAND
                && plugin.isMagnet(player.getInventory().getItemInMainHand())) return;
        if (!player.hasPermission("magnet.use")) return;

        if (player.isSneaking() && magnet.whitelist()) {
            new FilterMenu(plugin, player, item, magnet).open();
        } else {
            toggle(plugin, player, item);
        }
    }

    public static void toggle(MagnetAddon plugin, Player player, ItemStack item) {
        setEnabled(plugin, player, item, !plugin.store().get(player).enabled);
    }

    public static void setEnabled(MagnetAddon plugin, Player player, ItemStack item, boolean on) {
        PlayerStore.State state = plugin.store().get(player);
        state.enabled = on;
        plugin.store().save(player);
        player.sendMessage(plugin.message(state.enabled ? "enabled" : "disabled", item));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f, state.enabled ? 1.6f : 0.8f);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (plugin.isMagnet(event.getItemInHand())) event.setCancelled(true);
    }
}
