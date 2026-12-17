package net.domcraft.itemguard;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

/**
 * サーバー無しで確かめられるぶんだけを見る。
 *
 * <pre>
 * java -cp dist/itemguard-1.0.0.jar:&lt;paper-api&gt; net.domcraft.itemguard.SelfTest
 * </pre>
 *
 * <p>PDC の判定と config の読み込みは Bukkit の実装が要るのでここでは見られない。
 * それらは開発サーバーで実機確認する（README の「確認のしかた」）。
 */
public final class SelfTest {

    private static int ok;
    private static int ng;

    public static void main(String[] args) {
        System.out.println();
        System.out.println("== レシピがバニラかどうか");
        check("minecraft のレシピはバニラ扱い",
                CustomItems.isVanillaRecipe(new StubRecipe(NamespacedKey.minecraft("shulker_box"))));
        check("料理プラグインのレシピはバニラ扱いしない",
                !CustomItems.isVanillaRecipe(new StubRecipe(key("cookingplugin", "utensil_pot"))));
        check("農業のレシピはバニラ扱いしない",
                !CustomItems.isVanillaRecipe(new StubRecipe(key("agriculture", "tomato_seeds"))));
        check("mining のポーチ強化はバニラ扱いしない",
                !CustomItems.isVanillaRecipe(new StubRecipe(key("mining", "pouch_tier2"))));
        check("Keyed でないレシピは止めない側に倒す",
                !CustomItems.isVanillaRecipe(new PlainRecipe()));
        check("null のレシピは止めない側に倒す", !CustomItems.isVanillaRecipe(null));

        System.out.println();
        System.out.println("== 守る対象かどうか（サーバー無しで見られるぶん）");
        CustomItems items = new CustomItems(null);
        check("null は対象外", !items.isProtected(null));
        check("null 配列でも落ちない", !items.anyProtected((ItemStack[]) null));
        check("中身が null だけでも落ちない", !items.anyProtected(null, null));
        check("最初の1件が無ければ null", items.firstProtected(null, null) == null);

        System.out.println();
        System.out.println("== 同種装備の修理合成（サーバー無しで見られるぶん）");
        check("repair_item のキーは minecraft:repair_item",
                "minecraft:repair_item".equals(CustomItems.REPAIR_ITEM_RECIPE.toString()));
        check("repair_item 以外のバニラレシピは例外にしない",
                !items.isAllowedSameItemRepair(
                        new StubRecipe(NamespacedKey.minecraft("diamond_sword")), (ItemStack[]) null));
        check("マス目が null なら例外にしない",
                !items.isAllowedSameItemRepair(
                        new StubRecipe(CustomItems.REPAIR_ITEM_RECIPE), (ItemStack[]) null));
        check("マス目が空だけなら例外にしない（2個そろって初めて通す）",
                !items.isAllowedSameItemRepair(
                        new StubRecipe(CustomItems.REPAIR_ITEM_RECIPE), null, null, null, null));
        check("Keyed でないレシピは例外にしない",
                !items.isAllowedSameItemRepair(new PlainRecipe(), (ItemStack[]) null));
        check("ユニーク武器は例外にしない（null 配列でも落ちない）",
                items.firstUniqueWeapon((ItemStack[]) null) == null
                        && !items.isUniqueWeapon(null));
        check("null のレシピは例外にしない",
                !items.isAllowedSameItemRepair(null, (ItemStack[]) null));
        // 「同じ Material か」「守る名前空間が許可リストの中だけか」は ItemStack と PDC が要るので、
        // 開発サーバーでの実機確認に回す（README 参照）

        System.out.println();
        System.out.println("== ログ用の表示");
        check("null は「なし」", "なし".equals(CustomItems.describe(null)));
        // ItemStack を new するには動いているサーバーが要るので、
        // 空気や実アイテムの判定は開発サーバーでの実機確認に回す（README 参照）

        System.out.println();
        System.out.println("== selftest: OK " + ok + " / NG " + ng);
        if (ng > 0) {
            System.exit(1);
        }
    }

    private static NamespacedKey key(String namespace, String value) {
        return new NamespacedKey(namespace, value);
    }

    private static void check(String label, boolean condition) {
        if (condition) {
            ok++;
            System.out.println("  OK   " + label);
        } else {
            ng++;
            System.out.println("  NG   " + label);
        }
    }

    /** 名前空間だけ持つ最小のレシピ。 */
    private record StubRecipe(NamespacedKey key) implements Recipe, org.bukkit.Keyed {
        @Override
        public ItemStack getResult() {
            return new ItemStack(org.bukkit.Material.STONE);
        }

        @Override
        public NamespacedKey getKey() {
            return key;
        }
    }

    /** Keyed を実装していないレシピ。 */
    private static final class PlainRecipe implements Recipe {
        @Override
        public ItemStack getResult() {
            return new ItemStack(org.bukkit.Material.STONE);
        }
    }
}
