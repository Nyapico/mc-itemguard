package net.domcraft.itemguard.listener;

import net.domcraft.itemguard.CustomItems;
import net.domcraft.itemguard.ItemGuardPlugin;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Crafter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.ItemStack;

/** 作業台・クラフター・鍛冶台。 */
public final class CraftGuardListener implements Listener {

    private final ItemGuardPlugin plugin;

    public CraftGuardListener(ItemGuardPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * 作業台とインベントリの 2x2。
     *
     * <p>{@code PrepareItemCraftEvent} はキャンセルできないので、結果を空にして成立させない。
     * 料理プラグインも同じ形の歯止めを持っている（あちらは自分の PDC が付いていれば一律で空にする）。
     * こちらは**バニラのレシピのときだけ**空にするので、両方効いても矛盾しない。
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        if (!plugin.settings().enabled() || !plugin.settings().blockCrafting()) {
            return;
        }
        if (event.getRecipe() == null || !CustomItems.isVanillaRecipe(event.getRecipe())) {
            return;
        }
        if (isAllowedRepair(event.getRecipe(), event.getInventory().getMatrix())
                || plugin.customItems().isAllowedDispenserBow(event.getRecipe(), event.getInventory().getMatrix())) {
            return;
        }
        ItemStack found = plugin.customItems().firstProtected(event.getInventory().getMatrix());
        if (found == null) {
            return;
        }
        event.getInventory().setResult(new ItemStack(Material.AIR));
        log("作業台", found);
    }

    /**
     * 実際に結果を取るところ。<b>ここが本命。</b>
     *
     * <p>{@link PrepareItemCraftEvent} で結果を空にしても、レシピブックからの自動配置や
     * シフトクリックの経路では**サーバーが結果を計算し直すので、それだけでは止まらない**。
     * 2026-09-27 に開発サーバーで実測して分かった（宝石9個→鉄インゴットが通ってしまった）。
     * {@code CraftItemEvent} はキャンセルできるので、こちらで確実に止める。
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!plugin.settings().enabled() || !plugin.settings().blockCrafting()) {
            return;
        }
        if (event.getRecipe() == null || !CustomItems.isVanillaRecipe(event.getRecipe())) {
            return;
        }
        if (isAllowedRepair(event.getRecipe(), event.getInventory().getMatrix())
                || plugin.customItems().isAllowedDispenserBow(event.getRecipe(), event.getInventory().getMatrix())) {
            return;
        }
        // ユニーク武器は修理合成の例外から外してある。黙って結果枠が空になると
        // 「なぜ作れないのか」が分からないので、ここで理由を伝える。
        if (CustomItems.isRepairItemRecipe(event.getRecipe())) {
            ItemStack unique = plugin.customItems().firstUniqueWeapon(event.getInventory().getMatrix());
            if (unique != null) {
                event.setCancelled(true);
                event.getWhoClicked().sendMessage(ChatColor.RED
                        + "ユニーク武器は合成できません（鍛冶屋で修理してください）");
                log("作業台（ユニーク武器）", unique);
                return;
            }
        }
        ItemStack found = plugin.customItems().firstProtected(event.getInventory().getMatrix());
        if (found == null) {
            return;
        }
        event.setCancelled(true);
        log("作業台（実行）", found);
    }

    /**
     * 1.21 のクラフター（自動製作ブロック）。
     *
     * <p>{@code PrepareItemCraftEvent} は**作業台の画面でしか飛ばない**ので、
     * ここを塞がないとホッパーで流し込むだけで素材にされる。
     */
    @EventHandler(ignoreCancelled = true)
    public void onCrafterCraft(CrafterCraftEvent event) {
        if (!plugin.settings().enabled() || !plugin.settings().blockCrafting()) {
            return;
        }
        if (!CustomItems.isVanillaRecipe(event.getRecipe())) {
            return;
        }
        // ⚠ 修理合成の例外（isAllowedRepair）は**ここでは使わない**。
        // クラフターはホッパーで自動化できるので、通すと「鑑定済み装備を機械で素の装備に
        // 作り替え続ける」経路ができる。手で作業台を開くときだけ通す。
        if (!(event.getBlock().getState() instanceof Crafter crafter)) {
            return;
        }
        if (plugin.customItems().isAllowedDispenserBow(event.getRecipe(), crafter.getInventory().getContents())) {
            return;
        }
        ItemStack found = plugin.customItems().firstProtected(crafter.getInventory().getContents());
        if (found == null) {
            return;
        }
        event.setCancelled(true);
        log("クラフター", found);
    }

    /** 鍛冶台。ランダム武器（ダイヤの剣・斧）がネザライト化で作り替えられるのを止める。 */
    @EventHandler(ignoreCancelled = true)
    public void onPrepareSmithing(PrepareSmithingEvent event) {
        if (!plugin.settings().enabled() || !plugin.settings().blockSmithing()) {
            return;
        }
        // getContents() には**結果枠も含まれる**。素材3枠だけを見ないと自己ブロックになる
        org.bukkit.inventory.SmithingInventory inv = event.getInventory();
        // ⚠ 装備枠（getInputEquipment）は見てはいけない。
        // 鍛冶台の装備枠は「材料として消費されるもの」ではなく「強化される本体」で、
        // ネザライト強化や鎧の飾りでも PDC ごと引き継がれる。ここを弾くと
        // 鑑定済みのダイヤ装備がネザライトにできなくなる（2026-09-27 に本番で発生）。
        // 守るのはテンプレートと鉱石の2枠だけでよい。
        ItemStack found = plugin.customItems().firstProtected(
                inv.getInputTemplate(), inv.getInputMineral());
        if (found == null) {
            return;
        }
        event.setResult(null);
        log("鍛冶台", found);
    }

    /**
     * 同種装備の修理合成（{@code minecraft:repair_item}）として通してよいか。
     *
     * <p>鑑定済み装備2つを作業台で合わせたときだけ true。結果はバニラが新しい ItemStack を
     * 作るので PDC（鑑定フラグ・ランダムステータス）が落ち、**未鑑定の新品**になる。
     * 判定の中身は {@link CustomItems#isAllowedSameItemRepair} を参照。
     */
    private boolean isAllowedRepair(org.bukkit.inventory.Recipe recipe, ItemStack[] matrix) {
        return plugin.settings().allowSameItemRepair()
                && plugin.customItems().isAllowedSameItemRepair(recipe, matrix);
    }

    private void log(String where, ItemStack item) {
        if (plugin.settings().logBlocks()) {
            plugin.getLogger().info("[ItemGuard] " + where + "で " + CustomItems.describe(item)
                    + "（カスタムアイテム）が素材にされるのを止めました");
        }
    }
}
