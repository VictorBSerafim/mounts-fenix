package fenix.mounts;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldSaveEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Where each mount linked to a trumpet was last seen, to load only that chunk when it is called. Only events change it.
 * Everything runs on the server thread, except the writing of the file, which has a thread of its own.
 */
final class MountPlaces implements Listener {
    /** The rider is someone who left the server on the mount: the game keeps the animal with the player until they return. */
    record Place(NamespacedKey world, int chunkX, int chunkZ, UUID rider) {}

    private final Plugin plugin;
    private final Path file;
    private final NamespacedKey linkerKey;
    private final Map<UUID, Place> places = new HashMap<>();
    private final Map<UUID, AbstractHorse> loaded = new HashMap<>();
    private final ExecutorService writer = Executors.newSingleThreadExecutor(task -> new Thread(task, "MountsFenix places"));

    MountPlaces(Plugin plugin) {
        this.plugin = plugin;
        file = plugin.getDataFolder().toPath().resolve("trombetas.yml");
        linkerKey = new NamespacedKey(plugin, "linker");
        read(file.toFile());
        for (World world : Bukkit.getWorlds()) {
            world.getEntitiesByClass(AbstractHorse.class).forEach(this::arrived);
        }
    }

    private void read(File source) {
        ConfigurationSection saved = YamlConfiguration.loadConfiguration(source);
        for (String id : saved.getKeys(false)) {
            try {
                String rider = saved.getString(id + ".jogador");
                places.put(UUID.fromString(id), new Place(NamespacedKey.fromString(saved.getString(id + ".mundo", "")),
                    saved.getInt(id + ".chunk-x"), saved.getInt(id + ".chunk-z"), rider == null ? null : UUID.fromString(rider)));
            } catch (IllegalArgumentException wrong) {
                plugin.getLogger().warning("Ignored a broken entry in " + source.getName() + ": " + id);
            }
        }
    }

    /** Null when the mount has died or was never linked. */
    Place of(UUID mount) {
        return places.get(mount);
    }

    /** Who linked a trumpet to this animal first. Null when nobody did. */
    UUID linker(AbstractHorse mount) {
        String id = mount.getPersistentDataContainer().get(linkerKey, PersistentDataType.STRING);
        return id == null ? null : UUID.fromString(id);
    }

    void link(AbstractHorse mount, Player player) {
        mount.getPersistentDataContainer().set(linkerKey, PersistentDataType.STRING, player.getUniqueId().toString());
        arrived(mount);
    }

    private void arrived(AbstractHorse mount) {
        if (mount.getPersistentDataContainer().has(linkerKey)) {
            loaded.put(mount.getUniqueId(), mount);
            record(mount, null);
        }
    }

    private void record(AbstractHorse mount, UUID rider) {
        Location at = mount.getLocation();
        Place place = new Place(at.getWorld().getKey(), at.getBlockX() >> 4, at.getBlockZ() >> 4, rider);
        if (!place.equals(places.put(mount.getUniqueId(), place))) {
            write();
        }
    }

    /** For linked mounts. Does nothing with the others. */
    void moved(AbstractHorse mount) {
        if (isLinked(mount)) {
            record(mount, null);
        }
    }

    private boolean isLinked(Entity entity) {
        return entity instanceof AbstractHorse && loaded.containsKey(entity.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAdd(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof AbstractHorse mount) {
            arrived(mount);
        }
    }

    /** Comes when the chunk stops being used, a while before it is really unloaded, and when the animal changes dimension. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onLeave(EntityRemoveFromWorldEvent event) {
        if (isLinked(event.getEntity())) {
            AbstractHorse mount = loaded.remove(event.getEntity().getUniqueId());
            record(mount, null);
        }
    }

    /** For an animal that dies or goes away with its rider, this comes before the event above. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRemove(EntityRemoveEvent event) {
        if (!isLinked(event.getEntity()) || event.getCause() == EntityRemoveEvent.Cause.UNLOAD) {
            return;
        }
        UUID id = event.getEntity().getUniqueId();
        loaded.remove(id);
        if (event.getCause() != EntityRemoveEvent.Cause.PLAYER_QUIT) {
            places.remove(id);
            write();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        if (isLinked(event.getPlayer().getVehicle())) {
            record((AbstractHorse) event.getPlayer().getVehicle(), event.getPlayer().getUniqueId());
        }
    }

    /** If the server crashes, the animals come back where this save leaves them. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onSave(WorldSaveEvent event) {
        for (AbstractHorse mount : loaded.values()) {
            if (mount.getWorld().equals(event.getWorld())) {
                record(mount, null);
            }
        }
    }

    private void write() {
        YamlConfiguration all = new YamlConfiguration();
        places.forEach((id, place) -> {
            all.set(id + ".mundo", place.world().toString());
            all.set(id + ".chunk-x", place.chunkX());
            all.set(id + ".chunk-z", place.chunkZ());
            all.set(id + ".jogador", place.rider() == null ? null : place.rider().toString());
        });
        String text = all.saveToString();
        writer.execute(() -> {
            try {
                Path fresh = file.resolveSibling(file.getFileName() + ".new");
                Files.writeString(fresh, text, StandardCharsets.UTF_8);
                Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException failure) {
                plugin.getLogger().log(Level.SEVERE, "Could not save " + file, failure);
            }
        });
    }

    /** The server still has its players here, and those riding will take the animals with them. */
    void close() {
        for (AbstractHorse mount : loaded.values()) {
            Entity rider = mount.getPassengers().stream().filter(Player.class::isInstance).findFirst().orElse(null);
            record(mount, rider == null ? null : rider.getUniqueId());
        }
        writer.shutdown();
        try {
            if (!writer.awaitTermination(10, TimeUnit.SECONDS)) {
                plugin.getLogger().severe("Could not save " + file + " in time.");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
