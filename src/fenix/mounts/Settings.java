package fenix.mounts;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;

/** The values of config.yml, already checked. Percentages are kept as fractions (30% = 0.3). */
record Settings(boolean swimming, double vigorHealth, double featherJump, double featherFall, int iceRadius, int iceTicks,
                Map<Saddle, Map<NamespacedKey, Double>> loot, double otherLoot, Training training,
                List<Material> feedRecipe, int feedAmount, List<Material> trumpetRecipe, int trumpetWaitTicks,
                Map<HorseArmor, HorseArmors.Protection> armors, int voidWaitMinutes, ArmorBonusEffects.Strength armorBonuses,
                Map<ArmorBonus, Map<NamespacedKey, Double>> templateLoot, double otherTemplateLoot) {
    private static final int TICKS_PER_SECOND = 20;
    private static final int MAX_POINTS = 1_000_000;
    private static final int CRAFTING_SLOTS = 9;
    private static final Set<EntityType> TRAINABLE = EnumSet.of(EntityType.HORSE, EntityType.DONKEY, EntityType.MULE,
        EntityType.CAMEL, EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE);

    record Training(Set<EntityType> animals, TrainingLevels levels, double health, double jump,
                    double healing, double monsterProtection, boolean courage, double pointsPerBlock, int pointsPerJump, int ticksBetweenJumps, int pointsPerFeed) {}

    static Settings from(FileConfiguration config, Logger logger) {
        Reader in = new Reader(config, logger);
        Map<Saddle, Map<NamespacedKey, Double>> loot = new EnumMap<>(Saddle.class);
        for (Saddle saddle : Saddle.values()) {
            loot.put(saddle, in.chances("saque." + saddle.id));
        }
        Map<HorseArmor, HorseArmors.Protection> armors = new EnumMap<>(HorseArmor.class);
        for (HorseArmor armor : HorseArmor.values()) {
            String path = "armaduras." + armor.id;
            armors.put(armor, new HorseArmors.Protection(in.number(path + ".protecao", 0, 30), in.number(path + ".resistencia", 0, 20),
                in.number(path + ".empurrao", 0, 100) / 100));
        }
        Map<ArmorBonus, Map<NamespacedKey, Double>> templateLoot = new EnumMap<>(ArmorBonus.class);
        for (ArmorBonus bonus : ArmorBonus.values()) {
            templateLoot.put(bonus, in.chances("saque-dos-moldes." + bonus.id));
        }
        return new Settings(config.getBoolean("nado.ativo"),
            in.number("selas.vigor.coracoes", 0, 100) * 2,
            in.number("selas.pena.pulo", 0, 100) / 100, in.number("selas.pena.dano-de-queda", 0, 100) / 100,
            in.whole("selas.gelo.raio", 2, 6), (int) (in.number("selas.gelo.segundos", 1, 60) * TICKS_PER_SECOND),
            loot, in.number("saque.outros-data-packs", 0, 100) / 100,
            new Training(in.animals("treino.montarias"),
                new TrainingLevels(in.whole("treino.nivel-maximo", 1, 1000), in.whole("treino.custo-inicial", 1, MAX_POINTS),
                    in.whole("treino.custo-por-nivel", 0, MAX_POINTS)),
                in.number("treino.vida", 0, 100) / 100, in.number("treino.pulo", 0, 100) / 100,
                in.number("treino.cura", 1, 20), in.number("treino.couro-grosso", 0, 100) / 100, config.getBoolean("treino.coragem"),
                in.number("treino.por-100-blocos", 0, MAX_POINTS) / 100, in.whole("treino.por-salto", 0, MAX_POINTS),
                (int) (in.number("treino.segundos-entre-saltos", 0, 3600) * TICKS_PER_SECOND), in.whole("treino.por-racao", 0, MAX_POINTS)),
            in.recipe("racao.receita"), in.whole("racao.quantidade", 1, 64),
            in.recipe("trombeta.receita"), (int) (in.number("trombeta.segundos", 1, 3600) * TICKS_PER_SECOND),
            armors, in.whole("armaduras.espera-do-vazio", 0, 1440),
            new ArmorBonusEffects.Strength(in.number("bonus-das-armaduras.espinhos", 0, 100) / 100, in.number("bonus-das-armaduras.muralha", 0, 100) / 100,
                in.number("bonus-das-armaduras.guardia", 0, 100) / 100, in.whole("bonus-das-armaduras.espera-da-ultima-chance", 0, 1440)),
            templateLoot, in.number("saque-dos-moldes.outros-data-packs", 0, 100) / 100);
    }

    private record Reader(FileConfiguration config, Logger logger) {
        private Configuration defaults() {
            return Objects.requireNonNull(config.getDefaults());
        }

        double number(String path, double min, double max) {
            double value = config.getDouble(path, Double.NaN);
            if (value >= min && value <= max) {
                return value;
            }
            // Also covers text in place of a number and options missing from an older config.yml.
            double fallback = defaults().getDouble(path);
            if (config.isSet(path)) {
                logger.warning("Wrong value in config.yml: " + path + " must be from " + min + " to " + max + ". Using " + fallback + ".");
            }
            return fallback;
        }

        int whole(String path, int min, int max) {
            return (int) Math.round(number(path, min, max));
        }

        /** An empty section turns the loot of that item off. */
        Map<NamespacedKey, Double> chances(String path) {
            Map<NamespacedKey, Double> chances = new HashMap<>();
            ConfigurationSection section = config.isSet(path) ? config.getConfigurationSection(path) : defaults().getConfigurationSection(path);
            if (section == null) {
                return chances;
            }
            section.getValues(false).forEach((name, value) -> {
                NamespacedKey table = NamespacedKey.fromString(name);
                if (table != null && value instanceof Number percent && percent.doubleValue() >= 0 && percent.doubleValue() <= 100) {
                    chances.put(table, percent.doubleValue() / 100);
                } else {
                    logger.warning("Wrong value in config.yml, ignored: " + path + " " + name + " = " + value);
                }
            });
            return chances;
        }

        Set<EntityType> animals(String path) {
            Set<EntityType> animals = EnumSet.noneOf(EntityType.class);
            for (String name : config.getStringList(path)) {
                TRAINABLE.stream().filter(type -> type.name().equals(name)).findAny().ifPresentOrElse(animals::add,
                    () -> logger.warning("Unknown mount in " + path + ": " + name));
            }
            return animals;
        }

        List<Material> recipe(String path) {
            List<Material> recipe = new ArrayList<>();
            for (String name : config.getStringList(path)) {
                Material material = Material.matchMaterial(name);
                if (material == null || !material.isItem() || material.isAir()) {
                    logger.warning("Unknown item in " + path + ": " + name);
                } else {
                    recipe.add(material);
                }
            }
            if (!recipe.isEmpty() && recipe.size() <= CRAFTING_SLOTS) {
                return List.copyOf(recipe);
            }
            logger.warning(path + " must have from 1 to " + CRAFTING_SLOTS + " items. Using the default recipe.");
            return defaults().getStringList(path).stream().map(Material::valueOf).toList();
        }
    }
}
