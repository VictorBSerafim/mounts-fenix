package fenix.mounts;

import com.google.common.collect.ImmutableMultimap;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Camel;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Makes the animal match its saddle and its training. It can run any number of times: each bonus has a single place,
 * which is replaced or emptied. They are saved with the animal, because the game cuts its health to the maximum when
 * it loads and a bonus added later would come too late.
 */
final class Bonuses {
    private final MountItems items;
    private final Settings settings;
    private final Training training;
    private final NamespacedKey bonusKey;
    private final NamespacedKey bootsKey;

    Bonuses(Plugin plugin, MountItems items, Settings settings, Training training) {
        this.items = items;
        this.settings = settings;
        this.training = training;
        bonusKey = new NamespacedKey(plugin, "bonus");
        bootsKey = new NamespacedKey(plugin, "snow_boots");
    }

    void refresh(AbstractHorse mount) {
        if (!mount.isValid()) {
            return;
        }
        Saddle saddle = items.saddleOf(mount.getInventory().getSaddle());
        double trained = training.fraction(mount);

        double health = mount.getHealth();
        AttributeInstance maxHealth = mount.getAttribute(Attribute.MAX_HEALTH);
        set(maxHealth, maxHealth.getBaseValue() * settings.training().health() * trained
            + (saddle == Saddle.VIGOR ? settings.vigorHealth() : 0), Operation.ADD_NUMBER);
        // Replacing the bonus cuts the health for a moment.
        mount.setHealth(Math.min(health, maxHealth.getValue()));

        AttributeInstance jump = mount.getAttribute(Attribute.JUMP_STRENGTH);
        // The camel dashes instead of jumping. A higher dash is also a longer one, which would be a speed bonus.
        double higher = mount instanceof Camel ? 0
            : settings.training().jump() * trained + (saddle == Saddle.FEATHER ? settings.featherJump() : 0);
        set(jump, Jump.extraStrength(jump.getBaseValue(), 1 + higher), Operation.ADD_NUMBER);

        set(mount.getAttribute(Attribute.FALL_DAMAGE_MULTIPLIER), saddle == Saddle.FEATHER ? -settings.featherFall() : 0,
            Operation.MULTIPLY_SCALAR_1);
        wearBoots(mount, saddle == Saddle.SNOW);
    }

    private void set(AttributeInstance attribute, double amount, Operation operation) {
        AttributeModifier current = attribute.getModifier(bonusKey);
        if (current != null) {
            if (current.getAmount() == amount && current.getOperation() == operation) {
                return;
            }
            attribute.removeModifier(current);
        }
        if (amount != 0) {
            attribute.addModifier(new AttributeModifier(bonusKey, amount, operation));
        }
    }

    /**
     * The client also checks for leather boots before letting an animal stand on powder snow. They are not drawn on the
     * animal, no screen shows them, and they never drop.
     */
    private void wearBoots(AbstractHorse mount, boolean wear) {
        EntityEquipment equipment = mount.getEquipment();
        ItemStack current = equipment.getItem(EquipmentSlot.FEET);
        if (wear && current.isEmpty()) {
            equipment.setItem(EquipmentSlot.FEET, createBoots(), true);
            equipment.setDropChance(EquipmentSlot.FEET, 0);
        } else if (!wear && isBoots(current)) {
            equipment.setItem(EquipmentSlot.FEET, ItemStack.empty(), true);
        }
    }

    private ItemStack createBoots() {
        ItemStack boots = new ItemStack(Material.LEATHER_BOOTS);
        boots.editMeta(meta -> {
            meta.setUnbreakable(true);
            meta.setAttributeModifiers(ImmutableMultimap.of());
            meta.getPersistentDataContainer().set(bootsKey, PersistentDataType.BOOLEAN, true);
        });
        return boots;
    }

    private boolean isBoots(ItemStack item) {
        return item.getType() == Material.LEATHER_BOOTS && item.getPersistentDataContainer().has(bootsKey);
    }

    void removeBoots(List<ItemStack> drops) {
        drops.removeIf(this::isBoots);
    }
}
