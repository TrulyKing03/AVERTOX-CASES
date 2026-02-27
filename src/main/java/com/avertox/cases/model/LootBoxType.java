package com.avertox.cases.model;

import com.avertox.cases.util.Text;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class LootBoxType {
    private final String id;
    private final String displayName;
    private final Material iconMaterial;
    private final double cost;
    private final Map<Rarity, Double> rarityWeights;
    private final List<Reward> rewards;

    public LootBoxType(
        String id,
        String displayName,
        Material iconMaterial,
        double cost,
        Map<Rarity, Double> rarityWeights,
        List<Reward> rewards
    ) {
        this.id = id.toLowerCase(Locale.ROOT);
        this.displayName = displayName;
        this.iconMaterial = iconMaterial;
        this.cost = cost;
        this.rarityWeights = new EnumMap<>(rarityWeights);
        this.rewards = new ArrayList<>(rewards);
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Material getIconMaterial() {
        return iconMaterial;
    }

    public double getCost() {
        return cost;
    }

    public Map<Rarity, Double> getRarityWeights() {
        return rarityWeights;
    }

    public List<Reward> getRewards() {
        return rewards;
    }

    public List<Reward> getRewardsByRarity(Rarity rarity) {
        List<Reward> filtered = new ArrayList<>();
        for (Reward reward : rewards) {
            if (reward.getRarity() == rarity) {
                filtered.add(reward);
            }
        }
        return filtered;
    }

    public ItemStack createShopIcon(int owned, NamespacedKey key) {
        ItemStack icon = new ItemStack(iconMaterial);
        ItemMeta meta = icon.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Text.color(displayName));
            List<String> lore = new ArrayList<>();
            lore.add(Text.color("&7Price: &6$" + String.format(Locale.US, "%.2f", cost)));
            lore.add(Text.color("&7Owned: &f" + owned));
            lore.add("");
            lore.add(Text.color("&eClick to purchase one"));
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
            icon.setItemMeta(meta);
        }
        return icon;
    }
}
