package fenix.mounts;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.oddlama.vane.regions.Regions;
import org.oddlama.vane.regions.region.Region;
import org.oddlama.vane.regions.region.Role;
import org.oddlama.vane.regions.region.RoleSetting;

/** Ice changes the land, so vane must allow the rider to build there. */
final class VaneRegionAccess implements RegionAccess {
    private final Regions regions = (Regions) Bukkit.getPluginManager().getPlugin("vane-regions");

    @Override
    public boolean mayBuild(Player player, Block block) {
        Region region = regions.region_at(block);
        if (region == null) {
            return true;
        }
        Role role = region.region_group(regions).get_role(player.getUniqueId());
        return role.get_setting(RoleSetting.BUILD);
    }
}
