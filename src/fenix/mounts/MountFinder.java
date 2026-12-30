package fenix.mounts;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Brings a mount from a chunk that is not loaded. The chunk loads in the background, is held only while its animals are
 * read, and is let go right after.
 */
final class MountFinder {
    private static final int ENTITY_WAIT_TICKS = 200;

    private final Plugin plugin;
    /** Two searches may need the same chunk at the same time. */
    private final Map<Chunk, Integer> held = new HashMap<>();

    MountFinder(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Null when no loaded chunk has it. */
    static AbstractHorse loaded(UUID mount) {
        return Bukkit.getEntity(mount) instanceof AbstractHorse found && found.isValid() ? found : null;
    }

    /** Gives null when it is not there. The answer comes on the server thread. */
    void find(UUID mount, MountPlaces.Place place, World world, Consumer<AbstractHorse> answer) {
        search(mount, world, List.of(new int[] {place.chunkX(), place.chunkZ()}), found -> {
            if (found != null) {
                answer.accept(found);
                return;
            }
            // After a crash, the animal may be a little away from where it was last seen.
            List<int[]> around = new ArrayList<>();
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x != 0 || z != 0) {
                        around.add(new int[] {place.chunkX() + x, place.chunkZ() + z});
                    }
                }
            }
            search(mount, world, around, answer);
        });
    }

    private void search(UUID mount, World world, List<int[]> positions, Consumer<AbstractHorse> answer) {
        List<Chunk> chunks = new ArrayList<>();
        int[] missing = {positions.size()};
        for (int[] position : positions) {
            world.getChunkAtAsync(position[0], position[1], false).whenComplete((chunk, failure) -> {
                if (chunk != null) {
                    hold(chunk);
                    chunks.add(chunk);
                }
                if (--missing[0] == 0) {
                    waitForEntities(mount, chunks, answer);
                }
            });
        }
    }

    private void waitForEntities(UUID mount, List<Chunk> chunks, Consumer<AbstractHorse> answer) {
        if (!plugin.isEnabled()) {
            return;
        }
        new BukkitRunnable() {
            private int waited;

            @Override
            public void run() {
                AbstractHorse found = loaded(mount);
                if (found == null && waited++ < ENTITY_WAIT_TICKS && !chunks.stream().allMatch(Chunk::isEntitiesLoaded)) {
                    return;
                }
                cancel();
                try {
                    answer.accept(found);
                } finally {
                    chunks.forEach(MountFinder.this::release);
                }
            }
        }.runTaskTimer(plugin, 1, 1);
    }

    private void hold(Chunk chunk) {
        if (held.merge(chunk, 1, Integer::sum) == 1) {
            chunk.addPluginChunkTicket(plugin);
        }
    }

    private void release(Chunk chunk) {
        if (held.merge(chunk, -1, Integer::sum) == 0) {
            held.remove(chunk);
            chunk.removePluginChunkTicket(plugin);
        }
    }
}
