package net.domcraft.itemguard.listener;

import net.domcraft.itemguard.CustomItems;
import net.domcraft.itemguard.ItemGuardPlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Allay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;

import java.util.Locale;

/** 指定した名前空間のアイテムの設置・アレイへの受け渡しを止める。 */
public final class PlaceGuardListener implements Listener {

    private final ItemGuardPlugin plugin;

    public PlaceGuardListener(ItemGuardPlugin plugin) {
        this.plugin = plugin;
    }

    /** BlockMultiPlaceEvent もこのイベントを継承しているので、まとめて止める。 */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!plugin.settings().enabled() || !plugin.settings().blockPlacing()) {
            return;
        }
        ItemStack item = event.getItemInHand();
        if (!isUnplaceable(item)) {
            return;
        }
        event.setCancelled(true);
        log("ブロック設置", item);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAllayInteract(PlayerInteractEntityEvent event) {
        if (!plugin.settings().enabled() || !plugin.settings().blockAllay()
                || !(event.getRightClicked() instanceof Allay)) {
            return;
        }
        ItemStack item = event.getPlayer().getInventory().getItem(event.getHand());
        if (!isUnplaceable(item)) {
            return;
        }
        event.setCancelled(true);
        log("アレイへの受け渡し", item);
    }

    /** 指定した名前空間の PDC キーを1つでも持っているか。素材消費の保護とは独立。 */
    private boolean isUnplaceable(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (pdc.isEmpty()) {
            return false;
        }
        for (NamespacedKey key : pdc.getKeys()) {
            if (plugin.settings().unplaceableNamespaces()
                    .contains(key.getNamespace().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private void log(String where, ItemStack item) {
        if (plugin.settings().logBlocks()) {
            plugin.getLogger().info("[ItemGuard] " + where + "で " + CustomItems.describe(item)
                    + "（カスタムアイテム）が消えるのを止めました");
        }
    }
}
