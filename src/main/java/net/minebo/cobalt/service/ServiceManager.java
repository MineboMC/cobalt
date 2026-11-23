package net.minebo.cobalt.service;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.logging.Level;

public class ServiceManager {
    public static HashMap<JavaPlugin, List<CService>> services = new HashMap<>();

    public static void register(JavaPlugin plugin, CService... service) {
        for (CService s : service) {
            register(plugin, s);
        }
    }

    public static void register(JavaPlugin plugin, CService service) {
        services.computeIfAbsent(plugin, k -> new ArrayList<>()).add(service);
        service.onEnable();
    }

    /** Disables a plugin's services in reverse order, so later services can still use earlier ones. */
    public static void disable(JavaPlugin plugin) {
        List<CService> registered = services.remove(plugin);
        if (registered == null) return;

        for (CService service : registered.reversed()) {
            try {
                service.onDisable();
            } catch (Exception error) {
                plugin.getLogger().log(Level.SEVERE, "Could not disable service " + service.getName(), error);
            }
        }
    }

    public static List<CService> getServices(JavaPlugin plugin) {
        return services.get(plugin);
    }
}