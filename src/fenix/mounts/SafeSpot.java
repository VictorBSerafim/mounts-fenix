package fenix.mounts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Fluid;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.util.BoundingBox;

/** Finds solid ground close to a player where an animal fits. */
final class SafeSpot {
    private static final int REACH = 4;
    private static final double MIN_DISTANCE = 1.5;
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2, 3, -3};
    /** Kept free on each side, so that the animal does not arrive touching a wall or a cactus. */
    private static final double MARGIN = 0.1;
    /** Portals are here because a called mount must never change dimension. */
    private static final Set<Material> AVOIDED = EnumSet.of(Material.FIRE, Material.SOUL_FIRE, Material.CAMPFIRE,
        Material.SOUL_CAMPFIRE, Material.MAGMA_BLOCK, Material.CACTUS, Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE,
        Material.POWDER_SNOW, Material.COBWEB, Material.POINTED_DRIPSTONE, Material.NETHER_PORTAL, Material.END_PORTAL,
        Material.END_GATEWAY);
    private static final List<int[]> COLUMNS = columns();

    private SafeSpot() {}

    private static List<int[]> columns() {
        List<int[]> columns = new ArrayList<>();
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                if (Math.hypot(x, z) >= MIN_DISTANCE) {
                    columns.add(new int[] {x, z});
                }
            }
        }
        columns.sort(Comparator.comparingDouble(column -> Math.hypot(column[0], column[1])));
        return columns;
    }

    /** The place itself, moved to the middle of its block. Null when an animal does not fit there. */
    static Location at(Location feet, double width, double height) {
        // On a slab or a carpet, the block under the feet is the one they are in.
        for (int down = 0; down <= 1; down++) {
            Location spot = spotOn(feet, feet.getBlockX(), feet.getBlockY() - down, feet.getBlockZ(), width / 2 + MARGIN, height);
            if (spot != null) {
                return spot;
            }
        }
        return null;
    }

    /** Null when there is none. */
    static Location near(Location player, double width, double height) {
        for (int up : HEIGHTS) {
            for (int[] column : COLUMNS) {
                Location spot = spotOn(player, player.getBlockX() + column[0], player.getBlockY() - 1 + up,
                    player.getBlockZ() + column[1], width / 2 + MARGIN, height);
                if (spot != null) {
                    return spot;
                }
            }
        }
        return null;
    }

    private static Location spotOn(Location player, int x, int y, int z, double half, double height) {
        World world = player.getWorld();
        if (y < world.getMinHeight() || y + 1 + height >= world.getMaxHeight() || !areChunksLoaded(world, x, z, half)) {
            return null;
        }
        double top = 0;
        for (BoundingBox part : world.getBlockAt(x, y, z).getCollisionShape().getBoundingBoxes()) {
            top = Math.max(top, part.getMaxY());
        }
        // Nothing to stand on, or a fence.
        if (top == 0 || top > 1) {
            return null;
        }
        Location spot = new Location(world, x + 0.5, y + top, z + 0.5, player.getYaw(), 0);
        BoundingBox body = new BoundingBox(spot.getX() - half, spot.getY(), spot.getZ() - half,
            spot.getX() + half, spot.getY() + height, spot.getZ() + half);
        return world.getWorldBorder().isInside(spot) && !world.hasCollisionsIn(body.clone().shift(0, 0.01, 0)) && isHarmless(world, body)
            ? spot : null;
    }

    private static boolean areChunksLoaded(World world, int x, int z, double half) {
        int reach = (int) Math.ceil(half);
        return world.isChunkLoaded((x - reach) >> 4, (z - reach) >> 4) && world.isChunkLoaded((x + reach) >> 4, (z - reach) >> 4)
            && world.isChunkLoaded((x - reach) >> 4, (z + reach) >> 4) && world.isChunkLoaded((x + reach) >> 4, (z + reach) >> 4);
    }

    /** Also looks at the ground under the whole body, where there may be lava or magma. */
    private static boolean isHarmless(World world, BoundingBox body) {
        for (int x = floor(body.getMinX()); x <= floor(body.getMaxX()); x++) {
            for (int z = floor(body.getMinZ()); z <= floor(body.getMaxZ()); z++) {
                for (int y = floor(body.getMinY() - 0.01); y <= floor(body.getMaxY()); y++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (AVOIDED.contains(block.getType()) || world.getFluidData(x, y, z).getFluidType() != Fluid.EMPTY) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }
}
