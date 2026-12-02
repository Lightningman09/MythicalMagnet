package dev.lightningman.magnet;

import org.bukkit.configuration.ConfigurationSection;

public record MagnetSettings(
        double radius,
        double pullSpeed,
        boolean ownItemsOnly,
        boolean attractThrownItems,
        boolean requireInHand,
        boolean whitelist,
        int maxEntries) {

    public static MagnetSettings from(ConfigurationSection s) {
        if (s == null) return defaults();
        return new MagnetSettings(
                s.getDouble("radius", 8.0),
                s.getDouble("pull_speed", 0.6),
                s.getBoolean("own_items_only", true),
                s.getBoolean("attract_thrown_items", false),
                s.getBoolean("require_in_hand", false),
                s.getBoolean("whitelist", true),
                Math.max(1, Math.min(45, s.getInt("max_entries", 45))));
    }

    public static MagnetSettings defaults() {
        return new MagnetSettings(8.0, 0.6, true, false, false, true, 45);
    }
}
