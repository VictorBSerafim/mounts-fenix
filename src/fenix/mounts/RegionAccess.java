package fenix.mounts;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;

@FunctionalInterface
interface RegionAccess {
    RegionAccess UNRESTRICTED = (player, block) -> true;

    boolean mayBuild(Player player, Block block);
}
