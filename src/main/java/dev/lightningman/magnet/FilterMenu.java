package dev.lightningman.magnet;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class FilterMenu implements InventoryHolder {

    private static final int SIZE = 54;
    private static final int LIST_SLOTS = 45;
    private static final int SLOT_INFO = 45;
    private static final int SLOT_TOGGLE = 47;
    private static final int SLOT_MODE = 49;
    private static final int SLOT_CLEAR = 53;

    private final MagnetAddon plugin;
    private final Player player;
    private final ItemStack magnetItem;
    private final MagnetSettings magnet;
    private final List<String> slotKeys = new ArrayList<>();
    private final Inventory inventory;

    public FilterMenu(MagnetAddon plugin, Player player, ItemStack magnetItem, MagnetSettings magnet) {
        this.plugin = plugin;
        this.player = player;
        this.magnetItem = magnetItem.clone();
        this.magnet = magnet;
        this.inventory = plugin.getServer().createInventory(this, SIZE, plugin.message("menu-title", magnetItem));
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void open() {
        render();
        player.openInventory(inventory);
    }

    private int maxEntries() {
        return Math.min(LIST_SLOTS, magnet.maxEntries());
    }

    private void render() {
        PlayerStore.State state = plugin.store().get(player);
        inventory.clear();

        slotKeys.clear();
        int i = 0;
        for (var e : state.filter.entrySet()) {
            if (i >= LIST_SLOTS) break;
            ItemStack entry = e.getValue().clone();
            entry.setAmount(1);
            ItemMeta meta = entry.getItemMeta();
            if (meta != null) {
                List<Component> lore = new ArrayList<>();
                List<Component> old = meta.lore();
                if (old != null) lore.addAll(old);
                lore.add(hint("Click to remove"));
                meta.lore(lore);
                entry.setItemMeta(meta);
            }
            slotKeys.add(e.getKey());
            inventory.setItem(i++, entry);
        }

        ItemStack filler = button(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int s = LIST_SLOTS; s < SIZE; s++) inventory.setItem(s, filler);

        String mode = state.blacklist ? "blacklist" : "whitelist";
        inventory.setItem(SLOT_INFO, button(Material.BOOK, "How to use", List.of(
                hint("Click an item in YOUR inventory"),
                hint("to add it to your " + mode + "."),
                hint("Click an entry up here to remove it."),
                hint(state.filter.size() + "/" + maxEntries() + " entries"),
                hint(state.filter.isEmpty()
                        ? "Empty: pulls everything"
                        : ""))));

        inventory.setItem(SLOT_TOGGLE, state.enabled
                ? button(Material.LIME_DYE, "Magnet: ON", List.of(hint("Click to turn off")))
                : button(Material.GRAY_DYE, "Magnet: OFF", List.of(hint("Click to turn on"))));

        inventory.setItem(SLOT_MODE, state.blacklist
                ? button(Material.BLACK_WOOL, "Mode: Blacklist", List.of(
                        hint("Pulls everything EXCEPT listed items"),
                        hint("Click to switch to Whitelist")))
                : button(Material.WHITE_WOOL, "Mode: Whitelist", List.of(
                        hint("Pulls ONLY listed items"),
                        hint("Click to switch to Blacklist"))));

        inventory.setItem(SLOT_CLEAR, button(Material.BARRIER, "Clear list", List.of(hint("Removes every entry"))));
    }

    private void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        Inventory clicked = event.getClickedInventory();
        if (clicked == null) return;

        PlayerStore.State state = plugin.store().get(player);
        boolean changed = false;

        if (clicked == inventory) {
            int slot = event.getRawSlot();
            ItemStack current = event.getCurrentItem();
            if (slot < LIST_SLOTS) {
                if (slot < slotKeys.size() && state.filter.remove(slotKeys.get(slot)) != null) changed = true;
            } else if (slot == SLOT_TOGGLE) {
                MagnetListener.toggle(plugin, player, magnetItem);
                render();
                return;
            } else if (slot == SLOT_MODE) {
                state.blacklist = !state.blacklist;
                changed = true;
            } else if (slot == SLOT_CLEAR && !state.filter.isEmpty()) {
                state.filter.clear();
                changed = true;
            }
        } else {
            ItemStack item = event.getCurrentItem();
            if (item != null && !item.getType().isAir() && !plugin.isMagnet(item)) {
                String key = PlayerStore.key(item);
                if (state.filter.containsKey(key)) return;
                if (state.filter.size() >= maxEntries()) {
                    player.sendActionBar(plugin.message("list-full", magnetItem));
                } else {
                    state.filter.put(key, item.asOne());
                    changed = true;
                }
            }
        }

        if (changed) {
            plugin.store().save(player);
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
            render();
        }
    }

    private static ItemStack button(Material type, String name, List<Component> lore) {
        ItemStack stack = new ItemStack(type);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
        List<Component> lines = new ArrayList<>();
        for (Component c : lore) if (!Component.empty().equals(c)) lines.add(c);
        meta.lore(lines);
        stack.setItemMeta(meta);
        return stack;
    }

    private static Component hint(String text) {
        if (text.isEmpty()) return Component.empty();
        return Component.text(text, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false);
    }

    public static final class Listener implements org.bukkit.event.Listener {
        @EventHandler
        public void onClick(InventoryClickEvent event) {
            if (event.getView().getTopInventory().getHolder() instanceof FilterMenu menu) {
                menu.handleClick(event);
            }
        }

        @EventHandler
        public void onDrag(InventoryDragEvent event) {
            if (event.getView().getTopInventory().getHolder() instanceof FilterMenu) {
                event.setCancelled(true);
            }
        }
    }
}
