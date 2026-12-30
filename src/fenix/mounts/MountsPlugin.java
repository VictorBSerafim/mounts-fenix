package fenix.mounts;

import java.util.List;
import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

public final class MountsPlugin extends JavaPlugin {
    private Mounts mounts;
    private MountPlaces places;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Settings settings = Settings.from(getConfig(), getLogger());
        RegionAccess regions = Bukkit.getPluginManager().isPluginEnabled("vane-regions")
            ? new VaneRegionAccess() : RegionAccess.UNRESTRICTED;
        getLogger().info("vane-regions: " + (regions == RegionAccess.UNRESTRICTED ? "not found" : "connected"));

        MountItems items = new MountItems(this);
        Training training = new Training(this, settings.training());
        Bonuses bonuses = new Bonuses(this, items, settings, training);
        IceFloor ice = new IceFloor(regions, settings.iceRadius(), settings.iceTicks());
        places = new MountPlaces(this);
        HorseArmors armors = new HorseArmors(this, settings.armors());
        VoidRescue rescue = new VoidRescue(this, armors, places, settings.voidWaitMinutes());
        mounts = new Mounts(this, settings, items, bonuses, training, ice, rescue);
        Trumpets trumpets = new Trumpets(this, items, training, places, new MountFinder(this), settings.trumpetWaitTicks());
        for (Listener listener : List.of(ice, places, trumpets, armors, rescue, new TrainingPerks(this, training), new RideListener(mounts), new ChestLoot(settings, items, armors), new ArmorBonusEffects(this, armors, settings.armorBonuses()),
            new AnimalListener(this, mounts, new MountSheet(items, armors, training)))) {
            getServer().getPluginManager().registerEvents(listener, this);
        }
        Objects.requireNonNull(getCommand("montarias")).setExecutor(new MountsCommand(items, armors));
        Bukkit.addRecipe(items.feedRecipe(settings.feedRecipe(), settings.feedAmount()), true);
        Bukkit.addRecipe(items.trumpetRecipe(settings.trumpetRecipe()), true);
        // The Enderite plugin was first called EnderiteFenix.
        boolean enderite = Bukkit.getPluginManager().isPluginEnabled("GearFenix") || Bukkit.getPluginManager().isPluginEnabled("EnderiteFenix");
        getLogger().info("Enderite: " + (enderite ? "connected" : "not found, its horse armor has no recipe"));
        armors.register(enderite);
        offerTextures();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getVehicle() instanceof AbstractHorse mount) {
                mounts.start(mount);
            }
        }
    }

    private void offerTextures() {
        ConfigurationSection textures = getConfig().getConfigurationSection("texturas");
        if (textures == null || !textures.getBoolean("ativo")) {
            return;
        }
        try {
            getServer().getPluginManager().registerEvents(TexturePack.from(textures), this);
        } catch (IllegalArgumentException wrong) {
            getLogger().warning("Textures are off, wrong value in config.yml: " + wrong.getMessage());
        }
    }

    @Override
    public void onDisable() {
        if (mounts != null) {
            mounts.stopAll();
        }
        if (places != null) {
            places.close();
        }
    }
}
