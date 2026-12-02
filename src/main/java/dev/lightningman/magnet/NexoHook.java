package dev.lightningman.magnet;

import com.nexomc.nexo.api.events.NexoMechanicsRegisteredEvent;
import com.nexomc.nexo.mechanics.Mechanic;
import com.nexomc.nexo.mechanics.MechanicFactory;
import com.nexomc.nexo.mechanics.MechanicsManager;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

// kept separate so the plugin still loads without nexo
public final class NexoHook implements Listener {

    private final MagnetAddon plugin;
    private volatile Factory factory;

    public NexoHook(MagnetAddon plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMechanicsRegistered(NexoMechanicsRegisteredEvent event) {
        Factory f = new Factory();
        MechanicsManager.INSTANCE.registerMechanicFactory(f, true);
        factory = f;
        plugin.getLogger().info("Registered Nexo mechanic: magnet");
    }

    public @Nullable MagnetSettings settings(String nexoId) {
        Factory f = factory;
        if (f == null) return null;
        Mechanic m = f.getMechanic(nexoId);
        return m instanceof MagnetMechanic mm ? mm.settings : null;
    }

    static final class Factory extends MechanicFactory {
        Factory() {
            super("magnet");
        }

        @Override
        public @Nullable Mechanic parse(@NotNull ConfigurationSection section) {
            MagnetMechanic mechanic = new MagnetMechanic(this, section);
            addToImplemented(mechanic);
            return mechanic;
        }
    }

    static final class MagnetMechanic extends Mechanic {
        final MagnetSettings settings;

        MagnetMechanic(MechanicFactory factory, ConfigurationSection section) {
            super(factory, section);
            this.settings = MagnetSettings.from(section);
        }
    }
}
