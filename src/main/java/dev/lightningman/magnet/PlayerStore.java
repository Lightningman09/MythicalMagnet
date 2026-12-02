package dev.lightningman.magnet;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public final class PlayerStore implements Listener {

    public static final class State {
        public boolean enabled = false;
        public boolean blacklist = false;
        public final Map<String, ItemStack> filter = new LinkedHashMap<>();
    }

    private final MagnetAddon plugin;
    private final File dir;
    private final Map<UUID, State> cache = new HashMap<>();

    public PlayerStore(MagnetAddon plugin) {
        this.plugin = plugin;
        this.dir = new File(plugin.getDataFolder(), "players");
        dir.mkdirs();
    }

    public State get(Player player) {
        return cache.computeIfAbsent(player.getUniqueId(), this::load);
    }

    public static String key(ItemStack stack) {
        String id = MagnetAddon.nexoId(stack);
        return id != null ? "nexo:" + id : stack.getType().getKey().toString();
    }

    public boolean allows(State state, ItemStack stack) {
        if (state.filter.isEmpty()) {
            return true;
        }
        return state.filter.containsKey(key(stack)) != state.blacklist;
    }

    private State load(UUID id) {
        State state = new State();
        File file = new File(dir, id + ".yml");
        if (!file.exists()) return state;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        state.enabled = yml.getBoolean("enabled", false);
        state.blacklist = yml.getBoolean("blacklist", false);
        ConfigurationSection list = yml.getConfigurationSection("filter");
        if (list != null) {
            for (String k : list.getKeys(false)) {
                String key = list.getString(k + ".key");
                ItemStack icon = list.getItemStack(k + ".icon");
                if (key == null) continue;
                if (icon == null) {
                    Material m = Material.matchMaterial(key);
                    icon = new ItemStack(m != null && m.isItem() ? m : Material.PAPER);
                }
                state.filter.put(key, icon);
            }
        }
        return state;
    }

    public void save(Player player) {
        save(player.getUniqueId());
    }

    private void save(UUID id) {
        State state = cache.get(id);
        if (state == null) return;
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("enabled", state.enabled);
        yml.set("blacklist", state.blacklist);
        int i = 0;
        for (Map.Entry<String, ItemStack> e : state.filter.entrySet()) {
            yml.set("filter." + i + ".key", e.getKey());
            yml.set("filter." + i + ".icon", e.getValue());
            i++;
        }
        try {
            yml.save(new File(dir, id + ".yml"));
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not save magnet data for " + id, e);
        }
    }

    public void saveAll() {
        for (UUID id : cache.keySet()) save(id);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        save(id);
        cache.remove(id);
    }
}
