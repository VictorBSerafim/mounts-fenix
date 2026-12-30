package fenix.mounts;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Lets administrators get the items without searching for chests. */
final class MountsCommand implements TabExecutor {
    private static final String FEED = "racao";
    private static final String TRUMPET = "trombeta";
    private static final String ARMOR = "armadura-";
    private static final String TEMPLATE = "molde-";
    private static final int FEED_AMOUNT = 16;

    private final MountItems items;
    private final HorseArmors armors;

    MountsCommand(MountItems items, HorseArmors armors) {
        this.items = items;
        this.armors = armors;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            return false;
        }
        ItemStack item = itemFor(args[0]);
        if (item == null) {
            return false;
        }
        Player player = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : sender instanceof Player self ? self : null;
        if (player == null) {
            sender.sendMessage(Component.text("Diga o nome de um jogador que esteja no servidor.", NamedTextColor.RED));
            return true;
        }
        player.getInventory().addItem(item).values().forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        sender.sendMessage(Component.text("Entregue a " + player.getName() + ".", NamedTextColor.GREEN));
        return true;
    }

    /** Null for an unknown name. */
    private ItemStack itemFor(String name) {
        if (name.equals(FEED)) {
            return items.createFeed(FEED_AMOUNT);
        }
        if (name.equals(TRUMPET)) {
            return items.createTrumpet(null);
        }
        Saddle saddle = Saddle.byId(name);
        if (saddle != null) {
            return items.createSaddle(saddle);
        }
        ArmorBonus bonus = name.startsWith(TEMPLATE) ? ArmorBonus.byId(name.substring(TEMPLATE.length())) : null;
        if (bonus != null) {
            return armors.createTemplate(bonus);
        }
        HorseArmor armor = name.startsWith(ARMOR) ? HorseArmor.byId(name.substring(ARMOR.length())) : null;
        return armor == null ? null : armors.create(armor);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1) {
            // Null makes the server suggest player names.
            return args.length == 2 ? null : List.of();
        }
        List<String> options = new ArrayList<>();
        for (Saddle saddle : Saddle.values()) {
            options.add(saddle.id);
        }
        for (HorseArmor armor : HorseArmor.values()) {
            options.add(ARMOR + armor.id);
        }
        for (ArmorBonus bonus : ArmorBonus.values()) {
            options.add(TEMPLATE + bonus.id);
        }
        options.add(FEED);
        options.add(TRUMPET);
        options.removeIf(option -> !option.startsWith(args[0]));
        return options;
    }
}
