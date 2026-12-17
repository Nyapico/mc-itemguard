package net.domcraft.itemguard.command;

import net.domcraft.itemguard.ItemGuardPlugin;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /itemguard reload | check */
public final class ItemGuardCommand implements CommandExecutor, TabCompleter {

    private final ItemGuardPlugin plugin;

    public ItemGuardCommand(ItemGuardPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("itemguard.admin")) {
            sender.sendMessage(ChatColor.RED + "権限がありません");
            return true;
        }
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                plugin.reloadSettings();
                sender.sendMessage(ChatColor.GREEN + "ItemGuard の設定を読み直しました（守る名前空間 "
                        + plugin.settings().protectedNamespaces().size() + " 件）");
            }
            case "check" -> check(sender);
            default -> sender.sendMessage(ChatColor.RED + "使い方: /" + label + " reload | check");
        }
        return true;
    }

    /** 手に持っているアイテムの PDC 名前空間と、守る対象かどうかを出す。調査用。 */
    private void check(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "check はプレイヤーだけが使えます");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            sender.sendMessage(ChatColor.RED + "手に何も持っていません");
            return;
        }
        boolean guarded = plugin.customItems().isProtected(item);
        sender.sendMessage(ChatColor.AQUA + item.getType().name()
                + ChatColor.GRAY + " → " + (guarded ? ChatColor.GREEN + "守る対象" : ChatColor.YELLOW + "対象外"));

        ItemMeta meta = item.getItemMeta();
        if (meta == null || meta.getPersistentDataContainer().isEmpty()) {
            sender.sendMessage(ChatColor.GRAY + "  PDC なし");
            return;
        }
        for (NamespacedKey key : meta.getPersistentDataContainer().getKeys()) {
            boolean hit = plugin.settings().protectedNamespaces().contains(key.getNamespace());
            sender.sendMessage((hit ? ChatColor.GREEN : ChatColor.GRAY) + "  " + key);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1 && sender.hasPermission("itemguard.admin")) {
            for (String option : List.of("reload", "check")) {
                if (option.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    options.add(option);
                }
            }
        }
        return options;
    }
}
