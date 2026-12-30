package fenix.mounts;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.EntityBlockFormEvent;
import org.bukkit.util.BoundingBox;

/** The ice under mounts with the Ice saddle, and when it turns back into water. */
final class IceFloor implements Listener {
    private static final BlockData ICE = Material.FROSTED_ICE.createBlockData();

    private final RegionAccess regions;
    private final int radius;
    private final int duration;
    /** The tick each block melts. All last the same and return to the end when renewed, so the first is always the next. */
    private final Map<Block, Integer> melting = new LinkedHashMap<>();

    IceFloor(RegionAccess regions, int radius, int duration) {
        this.regions = regions;
        this.radius = radius;
        this.duration = duration;
    }

    boolean isEmpty() {
        return melting.isEmpty();
    }

    /** Still water under open air: the same that Frost Walker freezes. */
    static boolean isSurface(Block block) {
        return block.getType() == Material.WATER && ((Levelled) block.getBlockData()).getLevel() == 0
            && block.getRelative(0, 1, 0).getType().isAir();
    }

    boolean mayFreeze(Player rider, Block block) {
        return isSurface(block) && regions.mayBuild(rider, block);
    }

    void freezeAround(Block center, Entity mount, Player rider) {
        int now = Bukkit.getCurrentTick();
        List<Block> water = new ArrayList<>();
        World world = center.getWorld();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                // Half a block more, or the disc would have a single block sticking out on each side.
                if (x * x + z * z > radius * (radius + 1)
                    || !world.isChunkLoaded((center.getX() + x) >> 4, (center.getZ() + z) >> 4)) {
                    continue;
                }
                Block block = center.getRelative(x, 0, z);
                if (melting.remove(block) != null && block.getType() == Material.FROSTED_ICE) {
                    melting.put(block, now + duration);
                } else if (mayFreeze(rider, block)) {
                    water.add(block);
                }
            }
        }
        if (water.isEmpty()) {
            return;
        }
        Collection<Entity> swimmers = world.getNearbyEntities(
            BoundingBox.of(center.getRelative(-radius, 0, -radius), center.getRelative(radius, 0, radius)),
            entity -> entity instanceof LivingEntity || entity instanceof Boat);
        for (Block block : water) {
            BoundingBox box = BoundingBox.of(block);
            if (swimmers.stream().noneMatch(entity -> entity.getBoundingBox().overlaps(box)) && freeze(block, mount)) {
                melting.put(block, now + duration);
            }
        }
    }

    /** Announced like the ice of Frost Walker, so that plugins that protect land can refuse it. */
    private static boolean freeze(Block block, Entity mount) {
        BlockState ice = block.getState();
        ice.setBlockData(ICE);
        if (!new EntityBlockFormEvent(mount, block, ice).callEvent()) {
            return false;
        }
        block.setBlockData(ICE);
        return true;
    }

    void meltExpired() {
        int now = Bukkit.getCurrentTick();
        Iterator<Map.Entry<Block, Integer>> entries = melting.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<Block, Integer> entry = entries.next();
            if (entry.getValue() > now) {
                return;
            }
            Block block = entry.getKey();
            entries.remove();
            if (block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) {
                melt(block);
            } else {
                block.getWorld().getChunkAtAsync(block).thenRun(() -> melt(block));
            }
        }
    }

    void meltAll() {
        List.copyOf(melting.keySet()).forEach(IceFloor::melt);
        melting.clear();
    }

    private static void melt(Block block) {
        if (block.getType() == Material.FROSTED_ICE) {
            block.setType(Material.WATER);
        }
    }

    /** Frosted ice melts by itself, at random and even under the mount. This floor has its own time. */
    @EventHandler(ignoreCancelled = true)
    public void onMelt(BlockFadeEvent event) {
        if (!melting.isEmpty() && melting.containsKey(event.getBlock())) {
            event.setCancelled(true);
        }
    }
}
