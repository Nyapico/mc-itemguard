package net.domcraft.itemguard;

import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;

import java.util.Locale;
import java.util.Set;

/**
 * 「これは守るべきカスタムアイテムか」「このレシピはバニラか」の判定。
 *
 * <p>カスタムアイテムはどれも「バニラの素材 ＋ PDC」でできている。PDC のキーは
 * {@code new NamespacedKey(plugin, "…")} で作られるので、**名前空間がそのプラグインの名前**になる。
 * 設定に載っている名前空間のキーを1つでも持っていれば、守る対象とみなす。
 *
 * <p>「PDC が空でなければ全部守る」にしないのは、MPB・Towny・ExcellentCrates などが
 * ごく普通のアイテムにタグを付けていることがあり、それまで巻き込むと
 * 正規のクラフトが広範囲に止まるため。
 */
public final class CustomItems {

    private final GuardConfig config;

    public CustomItems(GuardConfig config) {
        this.config = config;
    }

    /** 守る名前空間の PDC キーを1つでも持っているか。null / 空 / メタ無しは false。 */
    public boolean isProtected(ItemStack item) {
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
            if (config.protectedNamespaces().contains(key.getNamespace().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    /** どれか1つでも守る対象か。マス目・かまど・醸造台の中身をまとめて見るのに使う。 */
    public boolean anyProtected(ItemStack... items) {
        if (items == null) {
            return false;
        }
        for (ItemStack item : items) {
            if (isProtected(item)) {
                return true;
            }
        }
        return false;
    }

    /** 守る対象のうち最初の1つ（ログに出す用）。無ければ null。 */
    public ItemStack firstProtected(ItemStack... items) {
        if (items == null) {
            return null;
        }
        for (ItemStack item : items) {
            if (isProtected(item)) {
                return item;
            }
        }
        return null;
    }

    /**
     * そのレシピがバニラのものか。
     *
     * <p><b>ここが要。</b> プラグインが登録したレシピは名前空間が自分の名前になるので、
     * バニラ（{@code minecraft}）のときだけ止めれば、料理の器具作成・ポーチ強化・
     * 種クラフトといった**自前のレシピには一切干渉しない**。
     *
     * <p>{@link Keyed} でないレシピ（まず無い）は、判断できないので**止めない**側に倒す。
     */
    public static boolean isVanillaRecipe(Recipe recipe) {
        if (!(recipe instanceof Keyed keyed)) {
            return false;
        }
        return NamespacedKey.MINECRAFT.equals(keyed.getKey().getNamespace());
    }

    /**
     * バニラの「同じ装備2つを重ねて修理する」レシピ。
     *
     * <p>サーバー jar の {@code data/minecraft/recipe/repair_item.json} が実体。
     * 1.21.8 の {@code RepairItemRecipe.assemble} は**新しい ItemStack を作り、
     * 最大耐久・合算ダメージ・エンチャント（呪い等）だけをコピーする**。
     * PDC（custom_data）・名前・lore・属性は引き継がれないので、
     * これを通すと結果は素のバニラ新品になる＝鑑定フラグが自然に消える。
     */
    public static final NamespacedKey REPAIR_ITEM_RECIPE = NamespacedKey.minecraft("repair_item");

    /**
     * 「同種の鑑定済み装備どうしの修理合成」として<b>通してよい</b>組み合わせか。
     *
     * <p>条件はすべて満たす必要がある。1つでも欠けたら今までどおり止める。
     * <ol>
     *   <li>レシピキーが {@code minecraft:repair_item}（他のバニラレシピは対象外）</li>
     *   <li>非空のマスがちょうど 2 つ（repair_item は必ず 2 個消費して 1 個になる）</li>
     *   <li>2 つの {@link Material} が同一（別種の装備は混ぜられない）</li>
     *   <li>どちらも守る対象であり、かつ<b>修理を許す名前空間だけ</b>で出来ている
     *       （{@code allow-same-item-repair.namespaces}。既定は domcore のみ）</li>
     *   <li>どちらも<b>ユニーク武器でない</b>（夜喰・重破の巨斧・レイピア等。
     *       希少武器を素のバニラ装備に化けさせて失う経路になるため除外する）</li>
     * </ol>
     *
     * <p>結果は 2 個 → 1 個で必ず減るうえ、PDC が落ちた素のバニラ装備になるので
     * 増殖にも「素材として安く食わせる」経路にもならない。
     */
    public boolean isAllowedSameItemRepair(Recipe recipe, ItemStack... matrix) {
        if (!isRepairItemRecipe(recipe)) {
            return false;
        }
        if (firstUniqueWeapon(matrix) != null) {
            return false;
        }
        if (matrix == null) {
            return false;
        }
        Material type = null;
        int count = 0;
        for (ItemStack item : matrix) {
            if (item == null || item.getType().isAir()) {
                continue;
            }
            ++count;
            if (count > 2) {
                return false;
            }
            if (type == null) {
                type = item.getType();
            } else if (type != item.getType()) {
                return false;
            }
            if (!isRepairAllowed(item)) {
                return false;
            }
        }
        return count == 2;
    }

    /** そのレシピが「同じ装備2つを重ねて修理する」バニラレシピか。 */
    public static boolean isRepairItemRecipe(Recipe recipe) {
        return recipe instanceof Keyed keyed && REPAIR_ITEM_RECIPE.equals(keyed.getKey());
    }

    /**
     * ユニーク武器の目印になる PDC キー名。
     *
     * <p>DomCore の {@code PDCManager#isUniqueWeapon} が見ているキーと同じもの
     * （{@code NamespacedKeys} の yoguire / yobami / heavy_greataxe / rapier / lance /
     * cypress_stick / wooden_bat / metal_bat / spear）。向こうが増えたらここにも足す。
     */
    private static final Set<String> UNIQUE_WEAPON_KEYS = Set.of(
            "yoguire", "yobami", "heavy_greataxe", "rapier", "lance",
            "cypress_stick", "wooden_bat", "metal_bat", "spear");

    /** ユニーク武器（夜喰・重破の巨斧・レイピア等）か。 */
    public boolean isUniqueWeapon(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        for (NamespacedKey key : pdc.getKeys()) {
            if (config.repairNamespaces().contains(key.getNamespace().toLowerCase(Locale.ROOT))
                    && UNIQUE_WEAPON_KEYS.contains(key.getKey().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    /** ユニーク武器のうち最初の1つ（メッセージとログに出す用）。無ければ null。 */
    public ItemStack firstUniqueWeapon(ItemStack... items) {
        if (items == null) {
            return null;
        }
        for (ItemStack item : items) {
            if (isUniqueWeapon(item)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 修理合成を許すカスタムアイテムか。
     *
     * <p>「許す名前空間の PDC を持っている」だけでは足りない。<b>守る対象の名前空間が
     * 1つでも許可リストの外にあれば false</b> にする。たとえば MMOItems の装備や
     * mining の特殊ツルハシは、通しても素のバニラ装備に化けるだけで得が無いので塞いだまま。
     */
    private boolean isRepairAllowed(ItemStack item) {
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
        boolean allowed = false;
        for (NamespacedKey key : pdc.getKeys()) {
            String namespace = key.getNamespace().toLowerCase(Locale.ROOT);
            boolean isAllowedNamespace = config.repairNamespaces().contains(namespace);
            if (config.protectedNamespaces().contains(namespace) && !isAllowedNamespace) {
                return false;
            }
            if (isAllowedNamespace) {
                allowed = true;
            }
        }
        return allowed;
    }

    /** 普通の鑑定対象の弓をディスペンサーの素材として消費する場合だけ許可する。 */
    public boolean isAllowedDispenserBow(Recipe recipe, ItemStack... matrix) {
        if (!(recipe instanceof Keyed keyed)
                || !NamespacedKey.minecraft("dispenser").equals(keyed.getKey()) || matrix == null) {
            return false;
        }
        int bows = 0;
        for (ItemStack item : matrix) {
            if (item == null || item.getType().isAir()) continue;
            if (!isProtected(item)) continue;
            if (item.getType() != Material.BOW || ++bows != 1) return false;
            PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
            boolean appraisal = false;
            for (NamespacedKey key : pdc.getKeys()) {
                String namespace = key.getNamespace().toLowerCase(Locale.ROOT);
                if (namespace.equals("domcore")) {
                    // 既知の鑑定タグのみ。他のDomCoreアイテムや新たな固有装備は通さない。
                    if (!Set.of("identified", "weapon_stats", "critical_up", "player_kills",
                            "mob_kills", "broken_blocks", "tilled_blocks", "ranged_hits",
                            "durability_saves").contains(key.getKey())) return false;
                    if (key.getKey().equals("identified")) appraisal = true;
                } else if (config.protectedNamespaces().contains(namespace)) {
                    return false;
                }
            }
            if (!appraisal) return false;
        }
        return bows == 1;
    }

    /** ログ用の短い名前。 */
    public static String describe(ItemStack item) {
        if (item == null) {
            return "なし";
        }
        return item.getType().name() + " x" + item.getAmount();
    }
}
