package fenix.mounts;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Camel;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** The points are stored on the animal. Foals are new animals, so they start from zero. */
final class Training {
    private final Settings.Training settings;
    private final NamespacedKey pointsKey;

    Training(Plugin plugin, Settings.Training settings) {
        this.settings = settings;
        pointsKey = new NamespacedKey(plugin, "training");
    }

    boolean canTrain(AbstractHorse mount) {
        // Camels need no taming: the game never marks them as tamed.
        return settings.animals().contains(mount.getType()) && mount.isAdult() && (mount.isTamed() || mount instanceof Camel);
    }

    TrainingLevels.Progress progress(AbstractHorse mount) {
        return settings.levels().of(points(mount));
    }

    boolean isComplete(AbstractHorse mount) {
        return progress(mount).level() == settings.levels().max();
    }

    int maxLevel() {
        return settings.levels().max();
    }

    /** From 0, untrained, to 1, at the maximum level. */
    double fraction(AbstractHorse mount) {
        long points = points(mount);
        return points == 0 ? 0 : (double) settings.levels().of(points).level() / settings.levels().max();
    }

    /** How many times faster than normal it heals by itself. */
    double healing(AbstractHorse mount) {
        return 1 + (settings.healing() - 1) * fraction(mount);
    }

    /** The part of the damage from monsters it does not take, from 0 to 1. */
    double monsterProtection(AbstractHorse mount) {
        return settings.monsterProtection() * fraction(mount);
    }

    boolean hasCourage(AbstractHorse mount) {
        return settings.courage() && canTrain(mount) && isComplete(mount);
    }

    /** Returns how many levels it went up. */
    int add(AbstractHorse mount, int points) {
        if (points <= 0 || isComplete(mount)) {
            return 0;
        }
        int before = progress(mount).level();
        mount.getPersistentDataContainer().set(pointsKey, PersistentDataType.LONG, points(mount) + points);
        return progress(mount).level() - before;
    }

    private long points(AbstractHorse mount) {
        return mount.getPersistentDataContainer().getOrDefault(pointsKey, PersistentDataType.LONG, 0L);
    }
}
