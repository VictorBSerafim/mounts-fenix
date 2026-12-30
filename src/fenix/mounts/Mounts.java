package fenix.mounts;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/** The mounts being ridden now. The task only exists while there is one, or while there is ice to melt. */
final class Mounts {
    private static final int ANNOUNCED_LEVELS = 10;

    final Settings settings;
    final MountItems items;
    final Bonuses bonuses;
    final Training training;
    final IceFloor ice;
    final VoidRescue rescue;
    final NamespacedKey buoyancyKey;
    private final Plugin plugin;
    private final Map<UUID, Ride> rides = new HashMap<>();
    private BukkitTask task;

    Mounts(Plugin plugin, Settings settings, MountItems items, Bonuses bonuses, Training training, IceFloor ice, VoidRescue rescue) {
        this.plugin = plugin;
        this.settings = settings;
        this.items = items;
        this.bonuses = bonuses;
        this.training = training;
        this.ice = ice;
        this.rescue = rescue;
        buoyancyKey = new NamespacedKey(plugin, "buoyancy");
    }

    void start(AbstractHorse mount) {
        Ride current = rides.get(mount.getUniqueId());
        if (current != null && current.mount == mount) {
            return;
        }
        rides.put(mount.getUniqueId(), new Ride(mount, this));
        if (task == null) {
            task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
        }
    }

    /** Null when nobody is riding it. */
    Ride rideOf(Entity mount) {
        return rides.get(mount.getUniqueId());
    }

    void stop(AbstractHorse mount) {
        Ride ride = rides.remove(mount.getUniqueId());
        if (ride != null) {
            ride.end();
        }
    }

    void stopAll() {
        rides.values().forEach(Ride::end);
        rides.clear();
        ice.meltAll();
    }

    private void tick() {
        for (Iterator<Ride> iterator = rides.values().iterator(); iterator.hasNext();) {
            Ride ride = iterator.next();
            if (!ride.tick()) {
                iterator.remove();
                ride.end();
            }
        }
        ice.meltExpired();
        if (rides.isEmpty() && ice.isEmpty()) {
            task.cancel();
            task = null;
        }
    }

    void train(AbstractHorse mount, int points) {
        if (!training.canTrain(mount) || training.add(mount, points) == 0) {
            return;
        }
        bonuses.refresh(mount);
        int level = training.progress(mount).level();
        mount.getWorld().playSound(mount, Sound.ENTITY_PLAYER_LEVELUP, SoundCategory.NEUTRAL, 0.6f, 1.4f);
        mount.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, mount.getLocation().add(0, 1, 0), 12, 0.6, 0.6, 0.6);
        if (level % ANNOUNCED_LEVELS == 0 || level == training.maxLevel()) {
            for (Entity passenger : mount.getPassengers()) {
                if (passenger instanceof Player player) {
                    player.sendMessage(Component.text("Sua montaria chegou ao nível " + level + " de treino.", NamedTextColor.GREEN));
                }
            }
        }
    }
}
