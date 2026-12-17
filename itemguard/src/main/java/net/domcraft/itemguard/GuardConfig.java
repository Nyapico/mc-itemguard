package net.domcraft.itemguard;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * config.yml の内容。読み込み時に1度だけ組み立てて、あとは読むだけ。
 *
 * <p>名前空間は小文字で持つ（{@code NamespacedKey} の名前空間は必ず小文字のため）。
 */
public final class GuardConfig {

    private final boolean enabled;
    private final Set<String> protectedNamespaces;
    private final Set<String> unplaceableNamespaces;
    private final boolean blockCrafting;
    private final boolean blockSmelting;
    private final boolean blockFuel;
    private final boolean blockSmithing;
    private final boolean blockBrewing;
    private final boolean blockPlacing;
    private final boolean blockAllay;
    private final boolean allowSameItemRepair;
    private final Set<String> repairNamespaces;
    private final boolean logBlocks;

    private GuardConfig(boolean enabled, Set<String> protectedNamespaces,
                        Set<String> unplaceableNamespaces, boolean blockCrafting,
                        boolean blockSmelting, boolean blockFuel, boolean blockSmithing,
                        boolean blockBrewing, boolean blockPlacing, boolean blockAllay,
                        boolean allowSameItemRepair,
                        Set<String> repairNamespaces, boolean logBlocks) {
        this.enabled = enabled;
        this.protectedNamespaces = protectedNamespaces;
        this.unplaceableNamespaces = unplaceableNamespaces;
        this.blockCrafting = blockCrafting;
        this.blockSmelting = blockSmelting;
        this.blockFuel = blockFuel;
        this.blockSmithing = blockSmithing;
        this.blockBrewing = blockBrewing;
        this.blockPlacing = blockPlacing;
        this.blockAllay = blockAllay;
        this.allowSameItemRepair = allowSameItemRepair;
        this.repairNamespaces = repairNamespaces;
        this.logBlocks = logBlocks;
    }

    public static GuardConfig load(FileConfiguration cfg) {
        Set<String> namespaces = new LinkedHashSet<>();
        for (String raw : cfg.getStringList("protected-namespaces")) {
            if (raw != null && !raw.isBlank()) {
                namespaces.add(raw.trim().toLowerCase(Locale.ROOT));
            }
        }
        // 設置・アレイへの受け渡しは、素材消費の保護とは独立して判定する。
        Set<String> unplaceableNamespaces = new LinkedHashSet<>();
        for (String raw : cfg.contains("unplaceable-namespaces")
                ? cfg.getStringList("unplaceable-namespaces") : List.of("dombetaticket")) {
            if (raw != null && !raw.isBlank()) {
                unplaceableNamespaces.add(raw.trim().toLowerCase(Locale.ROOT));
            }
        }
        // 修理合成（minecraft:repair_item）だけを通す名前空間。
        // ここに無い名前空間のカスタムアイテムは、同種どうしでも修理させない。
        Set<String> repairNamespaces = new LinkedHashSet<>();
        for (String raw : cfg.getStringList("allow-same-item-repair.namespaces")) {
            if (raw != null && !raw.isBlank()) {
                repairNamespaces.add(raw.trim().toLowerCase(Locale.ROOT));
            }
        }
        return new GuardConfig(
                cfg.getBoolean("enabled", true),
                Collections.unmodifiableSet(namespaces),
                Collections.unmodifiableSet(unplaceableNamespaces),
                cfg.getBoolean("block.crafting", true),
                cfg.getBoolean("block.smelting", true),
                cfg.getBoolean("block.fuel", true),
                cfg.getBoolean("block.smithing", true),
                cfg.getBoolean("block.brewing", true),
                cfg.getBoolean("block.placing", true),
                cfg.getBoolean("block.allay", true),
                cfg.getBoolean("allow-same-item-repair.enabled", true),
                Collections.unmodifiableSet(repairNamespaces),
                cfg.getBoolean("log-blocks", true));
    }

    public boolean enabled() {
        return enabled;
    }

    public Set<String> protectedNamespaces() {
        return protectedNamespaces;
    }

    public boolean blockCrafting() {
        return blockCrafting;
    }

    /** 設置・アレイへの受け渡しを止める名前空間。素材消費の保護とは独立。 */
    public Set<String> unplaceableNamespaces() {
        return unplaceableNamespaces;
    }

    public boolean blockPlacing() {
        return blockPlacing;
    }

    public boolean blockAllay() {
        return blockAllay;
    }

    public boolean blockSmelting() {
        return blockSmelting;
    }

    public boolean blockFuel() {
        return blockFuel;
    }

    public boolean blockSmithing() {
        return blockSmithing;
    }

    public boolean blockBrewing() {
        return blockBrewing;
    }

    /** 同種装備の修理合成（minecraft:repair_item）を通すか。 */
    public boolean allowSameItemRepair() {
        return allowSameItemRepair;
    }

    /** 修理合成を許す名前空間（既定は domcore だけ）。 */
    public Set<String> repairNamespaces() {
        return repairNamespaces;
    }

    public boolean logBlocks() {
        return logBlocks;
    }
}
