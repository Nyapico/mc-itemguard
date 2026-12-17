package net.domcraft.itemguard;

import net.domcraft.itemguard.command.ItemGuardCommand;
import net.domcraft.itemguard.listener.CraftGuardListener;
import net.domcraft.itemguard.listener.HeatGuardListener;
import net.domcraft.itemguard.listener.PlaceGuardListener;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * カスタムアイテムがバニラのレシピで素材として消費されるのを止める。
 *
 * <p>止めるのは**バニラのレシピ（名前空間が minecraft）だけ**。プラグインが自分で登録した
 * レシピ（料理の器具作成、宝石ポーチの強化、種のクラフト）は名前空間が違うので素通しする。
 * そのため既存プラグインのレシピ仕様には干渉しない。
 */
public final class ItemGuardPlugin extends JavaPlugin {

    private GuardConfig settings;
    private CustomItems customItems;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();

        getServer().getPluginManager().registerEvents(new CraftGuardListener(this), this);
        getServer().getPluginManager().registerEvents(new HeatGuardListener(this), this);
        getServer().getPluginManager().registerEvents(new PlaceGuardListener(this), this);

        ItemGuardCommand command = new ItemGuardCommand(this);
        if (getCommand("itemguard") != null) {
            getCommand("itemguard").setExecutor(command);
            getCommand("itemguard").setTabCompleter(command);
        }

        getLogger().info("守る名前空間 " + settings.protectedNamespaces().size() + " 件: "
                + String.join(", ", settings.protectedNamespaces()));
        if (!settings.enabled()) {
            getLogger().warning("enabled: false のため、何も止めません");
        }
    }

    @Override
    public void onDisable() {
        // 何も持たないので後始末は無い
    }

    /** config.yml を読み直す。/itemguard reload から呼ばれる。 */
    public void reloadSettings() {
        reloadConfig();
        loadSettings();
    }

    private void loadSettings() {
        // jar を更新して新しいキーが増えても既定値が入るようにする。
        // （saveDefaultConfig だけだと既存の config に新セクションが追加されない）
        getConfig().options().copyDefaults(true);
        saveConfig();

        this.settings = GuardConfig.load(getConfig());
        this.customItems = new CustomItems(this.settings);
    }

    public GuardConfig settings() {
        return settings;
    }

    public CustomItems customItems() {
        return customItems;
    }
}
