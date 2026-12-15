package net.minebo.cobalt.service.hologram;

import lombok.RequiredArgsConstructor;
import net.minebo.cobalt.Cobalt;
import net.minebo.cobalt.service.hologram.registry.HologramRegistry;
import net.minebo.cobalt.service.store.MemoryConfiguration;
import net.minebo.cobalt.service.store.StoreService;
import org.apache.commons.lang3.EnumUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display.Billboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public final class HologramStore {

    private static final String COLLECTION = "holograms";

    private final StoreService store;
    private final HologramRegistry registry;

    public void save(Hologram hologram) {
        YamlConfiguration data = MemoryConfiguration.empty();
        data.set("id", hologram.id());
        data.set("internal", hologram.internal());
        data.set("lineSpacing", hologram.lineSpacing());
        data.set("viewDistance", hologram.viewDistance());
        data.set("billboard", hologram.billboard().name());
        data.set("doubleSided", hologram.doubleSided());
        data.set("scale", hologram.scale());
        data.set("yaw", hologram.yaw());
        data.set("pitch", hologram.pitch());
        if (hologram.worldName() != null) {
            data.set("world", hologram.worldName());
            data.set("x", hologram.x());
            data.set("y", hologram.y());
            data.set("z", hologram.z());
        }
        data.set("lines", List.copyOf(hologram.lines()));
        store.save(COLLECTION, hologram.id(), data);
    }

    public void delete(Hologram hologram) {
        store.delete(COLLECTION, hologram.id());
    }

    public void loadAll() {
        readAll().forEach(registry::register);
    }

    List<Hologram> reload() throws IOException {
        store.backend().reload(COLLECTION);
        return readAll();
    }

    private List<Hologram> readAll() {
        List<Hologram> holograms = new ArrayList<>();
        for (String key : store.keys(COLLECTION)) {
            ConfigurationSection section = store.load(COLLECTION, key);
            if (section == null) {
                continue;
            }
            Hologram hologram = read(section);
            if (hologram != null) {
                holograms.add(hologram);
            }
        }
        return holograms;
    }

    private Hologram read(ConfigurationSection section) {
        try {
            String id = section.getString("id");
            if (id == null || id.isBlank()) {
                return null;
            }
            int entityId = registry.nextBaseEntityId();
            Hologram hologram = new Hologram(id, entityId, null, true);
            hologram.setPosition(
                    section.getString("world", "world"),
                    section.getDouble("x"),
                    section.getDouble("y"),
                    section.getDouble("z")
            );
            hologram.setInternal(section.getBoolean("internal", false));
            hologram.setLineSpacing(section.getDouble("lineSpacing", 0.28D));
            hologram.setViewDistance(section.getDouble("viewDistance", 32.0D));
            hologram.setBillboard(EnumUtils.getEnumIgnoreCase(Billboard.class, section.getString("billboard"), Billboard.CENTER));
            hologram.setDoubleSided(section.getBoolean("doubleSided", false));
            hologram.setScale((float) section.getDouble("scale", 1.0D));
            hologram.setRotation((float) section.getDouble("yaw"), (float) section.getDouble("pitch"));
            List<String> lines = section.getStringList("lines");
            hologram.setLines(lines == null ? new ArrayList<>() : lines);
            return hologram;
        } catch (Exception exception) {
            Cobalt.getInstance().getLogger().warning("[Holograms] Could not load hologram " + section.getName() + ": " + exception);
            return null;
        }
    }
}
