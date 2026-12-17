package net.domcraft.itemguard.listener;

import net.domcraft.itemguard.CustomItems;
import net.domcraft.itemguard.ItemGuardPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.FurnaceBurnEvent;
import org.bukkit.event.inventory.FurnaceSmeltEvent;
import org.bukkit.inventory.ItemStack;

/** かまど系と醸造台。クラフト以外でカスタムアイテムが消える経路。 */
public final class HeatGuardListener implements Listener {

    private final ItemGuardPlugin plugin;

    public HeatGuardListener(ItemGuardPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * かまど・高炉・燻製器。
     *
     * <p>フライパンと包丁は {@code IRON_SWORD} なので精錬すると鉄塊になる。
     * 生肉・生魚をベースにした食材も焼けてしまう。
     */
    @EventHandler(ignoreCancelled = true)
    public void onSmelt(FurnaceSmeltEvent event) {
        if (!plugin.settings().enabled() || !plugin.settings().blockSmelting()) {
            return;
        }
        ItemStack source = event.getSource();
        if (!plugin.customItems().isProtected(source)) {
            return;
        }
        event.setCancelled(true);
        log("かまど", source);
    }

    /**
     * 燃料にされるのを止める。まな板（木の感圧板）や発酵樽（樽）は木製なので燃える。
     *
     * <p>ここをキャンセルするとかまどは火が付かないだけで、燃料は消費されない。
     */
    @EventHandler(ignoreCancelled = true)
    public void onBurn(FurnaceBurnEvent event) {
        if (!plugin.settings().enabled() || !plugin.settings().blockFuel()) {
            return;
        }
        ItemStack fuel = event.getFuel();
        if (!plugin.customItems().isProtected(fuel)) {
            return;
        }
        event.setCancelled(true);
        log("燃料", fuel);
    }

    /** 醸造台。醤油・みりん・酢・炭酸水は {@code GLASS_BOTTLE} なので瓶として置ける。 */
    @EventHandler(ignoreCancelled = true)
    public void onBrew(BrewEvent event) {
        if (!plugin.settings().enabled() || !plugin.settings().blockBrewing()) {
            return;
        }
        // getContents() には**燃料枠（ブレイズパウダー）も含まれる**。
        // そこにタグ付きの粉が入っているだけで正常な醸造まで止まるので、瓶3枠と材料だけを見る
        org.bukkit.inventory.BrewerInventory brewer = event.getContents();
        ItemStack found = plugin.customItems().firstProtected(
                brewer.getItem(0), brewer.getItem(1), brewer.getItem(2), brewer.getIngredient());
        if (found == null) {
            return;
        }
        event.setCancelled(true);
        log("醸造台", found);
    }

    private void log(String where, ItemStack item) {
        if (plugin.settings().logBlocks()) {
            plugin.getLogger().info("[ItemGuard] " + where + "で " + CustomItems.describe(item)
                    + "（カスタムアイテム）が消えるのを止めました");
        }
    }
}
