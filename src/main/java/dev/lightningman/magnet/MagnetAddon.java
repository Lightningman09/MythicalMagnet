package dev.lightningman.magnet;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class MagnetAddon extends JavaPlugin {

    public static final NamespacedKey NEXO_ID = new NamespacedKey("nexo", "id");
    public static final NamespacedKey BUNDLE_IDS = new NamespacedKey("mythicalbundle", "ids");

    private PlayerStore store;
    private OwnershipTracker ownership;
    private BukkitTask pullTask;
    private @Nullable NexoHook nexo;
    private MagnetSettings fallbackSettings = MagnetSettings.defaults();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadFallback();

        store = new PlayerStore(this);
        ownership = new OwnershipTracker(this);

        var pm = getServer().getPluginManager();
        pm.registerEvents(store, this);
        pm.registerEvents(ownership, this);
        pm.registerEvents(new MagnetListener(this), this);
        pm.registerEvents(new FilterMenu.Listener(), this);

        if (pm.getPlugin("Nexo") != null) {
            nexo = new NexoHook(this);
            pm.registerEvents(nexo, this);
            getLogger().info("Nexo found: magnet settings come from Mechanics.magnet (fallback: config.yml).");
        } else {
            getLogger().info("Nexo not found: using fallback-magnet settings from config.yml. Use /magnet give for a test item.");
        }

        PluginCommand cmd = getCommand("magnet");
        if (cmd != null) {
            MagnetCommand handler = new MagnetCommand(this);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }

        startTask();
    }

    @Override
    public void onDisable() {
        if (pullTask != null) pullTask.cancel();
        if (store != null) store.saveAll();
    }

    public void reload() {
        reloadConfig();
        loadFallback();
        startTask();
    }

    private void loadFallback() {
        fallbackSettings = MagnetSettings.from(getConfig().getConfigurationSection("fallback-magnet.settings"));
    }

    private void startTask() {
        if (pullTask != null) pullTask.cancel();
        long interval = Math.max(1, getConfig().getLong("interval-ticks", 2));
        pullTask = new MagnetTask(this).runTaskTimer(this, interval, interval);
    }

    public static @Nullable String nexoId(@Nullable ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) return null;
        return stack.getItemMeta().getPersistentDataContainer().get(NEXO_ID, PersistentDataType.STRING);
    }

    private List<String> fallbackIds() {
        List<String> ids = getConfig().getStringList("fallback-magnet.item-ids");
        return ids.isEmpty() ? List.of("mythical_magnet") : ids;
    }

    public @Nullable MagnetSettings settings(@Nullable ItemStack stack) {
        String id = nexoId(stack);
        return id == null ? null : settingsFor(id);
    }

    public @Nullable MagnetSettings settingsFor(String id) {
        if (nexo != null) {
            MagnetSettings s = nexo.settings(id);
            if (s != null) return s;
        }
        return fallbackIds().contains(id) ? fallbackSettings : null;
    }

    public boolean isMagnet(@Nullable ItemStack stack) {
        return settings(stack) != null;
    }

    public @Nullable MagnetHit findMagnet(PlayerInventory inv) {
        ItemStack[] hands = {inv.getItemInMainHand(), inv.getItemInOffHand()};
        for (ItemStack s : hands) {
            MagnetSettings m = settings(s);
            if (m != null) return new MagnetHit(s, m);
        }
        for (ItemStack s : inv.getContents()) {
            MagnetSettings m = settings(s);
            if (m != null && !m.requireInHand()) return new MagnetHit(s, m);
        }
        for (ItemStack s : inv.getContents()) {
            if (s == null || s.getType().isAir() || !s.hasItemMeta()) continue;
            String ids = s.getItemMeta().getPersistentDataContainer().get(BUNDLE_IDS, PersistentDataType.STRING);
            if (ids == null) continue;
            for (String id : ids.split(",")) {
                MagnetSettings m = settingsFor(id);
                if (m != null && !m.requireInHand()) return new MagnetHit(s, m);
            }
        }
        return null;
    }

    public record MagnetHit(ItemStack item, MagnetSettings settings) {}

    // copy of the nexo item for testing without nexo (no custom model)
    public ItemStack createTestItem() {
        MiniMessage mm = MiniMessage.miniMessage();
        ItemStack stack = new ItemStack(Material.HOPPER);
        ItemMeta meta = stack.getItemMeta();
        meta.itemName(mm.deserialize("<gold>Mythical Magnet"));
        List<Component> lore = new ArrayList<>();
        for (String line : List.of("Attracts items in an 8 block radius", "Right-click to toggle on/off", "Only attracts your own items")) {
            lore.add(mm.deserialize("<gold>" + line).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(NEXO_ID, PersistentDataType.STRING, fallbackIds().getFirst());
        stack.setItemMeta(meta);
        return stack;
    }

    public Component message(String key, @Nullable ItemStack item) {
        Component name = Component.text("Magnet");
        if (item != null && item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta.hasItemName()) name = meta.itemName();
            else if (meta.hasDisplayName() && meta.displayName() != null) name = meta.displayName();
        }
        String raw = getConfig().getString("messages." + key, key);
        return MiniMessage.miniMessage().deserialize(raw, Placeholder.component("item", name));
    }

    public PlayerStore store() {
        return store;
    }

    public OwnershipTracker ownership() {
        return ownership;
    }
}
