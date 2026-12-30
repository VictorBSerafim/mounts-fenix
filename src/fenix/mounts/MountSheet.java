package fenix.mounts;

import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Camel;
import org.bukkit.entity.Llama;
import org.bukkit.entity.Player;

/** What a sheet of paper tells about a mount. It goes to the chat because several plugins fight over the action bar. */
final class MountSheet {
    /** On common ground, a rider's 0.98 input is slowed down to 0.546 of its speed each tick, 20 times per second. */
    private static final double BLOCKS_PER_SECOND = 20 * 0.98 / (1 - 0.546);
    private static final double CAMEL_DASH_LIFT = 1.4285;
    private static final Locale LOCALE = Locale.of("pt", "BR");

    private final MountItems items;
    private final HorseArmors armors;
    private final Training training;

    MountSheet(MountItems items, HorseArmors armors, Training training) {
        this.items = items;
        this.armors = armors;
        this.training = training;
    }

    void show(Player player, AbstractHorse mount) {
        double strength = mount.getAttribute(Attribute.JUMP_STRENGTH).getValue();
        TextComponent.Builder sheet = Component.text()
            .append(mount.name().colorIfAbsent(NamedTextColor.GOLD));
        line(sheet, "Vida", number(mount.getHealth() / 2) + " de " + number(mount.getAttribute(Attribute.MAX_HEALTH).getValue() / 2) + " corações");
        line(sheet, "Velocidade", number(mount.getAttribute(Attribute.MOVEMENT_SPEED).getValue() * BLOCKS_PER_SECOND) + " blocos por segundo");
        if (!(mount instanceof Llama)) {
            line(sheet, "Pulo", number(Jump.height(mount instanceof Camel ? strength * CAMEL_DASH_LIFT : strength)) + " blocos");
        }
        if (training.canTrain(mount)) {
            TrainingLevels.Progress progress = training.progress(mount);
            line(sheet, "Treino", "nível " + progress.level() + " de " + training.maxLevel()
                + (training.isComplete(mount) ? "" : " (" + progress.points() + " de " + progress.needed() + " pontos)"));
            if (progress.level() > 0) {
                line(sheet, "Cura natural", number(training.healing(mount)) + " vezes a normal");
                line(sheet, "Dano de monstros", number(training.monsterProtection(mount) * 100) + "% menor");
            }
            if (training.hasCourage(mount)) {
                line(sheet, "Coragem", "não empina ao levar dano");
            }
        }
        Saddle saddle = items.saddleOf(mount.getInventory().getSaddle());
        if (saddle != null) {
            sheet.appendNewline().append(Component.text(saddle.title, saddle.color));
        }
        ArmorBonus bonus = armors.bonusOf(mount);
        if (bonus != null) {
            sheet.appendNewline().append(Component.text("Armadura com " + bonus.title, bonus.color));
        }
        player.sendMessage(sheet);
    }

    private static void line(TextComponent.Builder sheet, String label, String value) {
        sheet.appendNewline().append(Component.text(label + ": ", NamedTextColor.GRAY)).append(Component.text(value, NamedTextColor.WHITE));
    }

    private static String number(double value) {
        return String.format(LOCALE, "%.1f", value);
    }
}
