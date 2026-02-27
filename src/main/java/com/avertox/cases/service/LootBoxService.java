package com.avertox.cases.service;

import com.avertox.cases.AvertoxCasesPlugin;
import com.avertox.cases.model.LootBoxType;
import com.avertox.cases.model.Rarity;
import com.avertox.cases.model.Reward;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

public final class LootBoxService {
    private final AvertoxCasesPlugin plugin;
    private final Map<String, LootBoxType> boxes = new LinkedHashMap<>();

    public LootBoxService(AvertoxCasesPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadFromConfig(FileConfiguration config) {
        Map<String, LootBoxType> parsed = new LinkedHashMap<>();
        ConfigurationSection boxesSection = config.getConfigurationSection("boxes");
        if (boxesSection == null) {
            plugin.getLogger().warning("No boxes section found in config.yml");
            boxes.clear();
            return;
        }

        for (String boxId : boxesSection.getKeys(false)) {
            ConfigurationSection boxSection = boxesSection.getConfigurationSection(boxId);
            if (boxSection == null) {
                continue;
            }
            String displayName = boxSection.getString("display-name", "&f" + boxId);
            Material iconMaterial = parseMaterial(boxSection.getString("material"), Material.CHEST);
            double cost = Math.max(0.0D, boxSection.getDouble("cost", 0.0D));

            Map<Rarity, Double> rarityWeights = parseRarityWeights(boxSection.getConfigurationSection("rarity-chances"));
            List<Reward> rewards = parseRewards(boxSection);
            if (rewards.isEmpty()) {
                plugin.getLogger().warning("Skipping box '" + boxId + "' because it has no valid rewards.");
                continue;
            }
            LootBoxType box = new LootBoxType(boxId, displayName, iconMaterial, cost, rarityWeights, rewards);
            parsed.put(box.getId(), box);
        }

        boxes.clear();
        boxes.putAll(parsed);
        plugin.getLogger().info("Loaded " + boxes.size() + " loot box types.");
    }

    private Map<Rarity, Double> parseRarityWeights(ConfigurationSection section) {
        Map<Rarity, Double> map = new EnumMap<>(Rarity.class);
        if (section == null) {
            return map;
        }
        for (String key : section.getKeys(false)) {
            double value = section.getDouble(key, 0.0D);
            if (value <= 0.0D) {
                continue;
            }
            map.put(Rarity.fromString(key), value);
        }
        return map;
    }

    private List<Reward> parseRewards(ConfigurationSection boxSection) {
        List<Reward> rewards = new ArrayList<>();
        if (boxSection.isList("rewards")) {
            List<Map<?, ?>> maps = boxSection.getMapList("rewards");
            int index = 0;
            for (Map<?, ?> map : maps) {
                Reward reward = parseRewardMap(map, "reward_" + index++);
                if (reward != null) {
                    rewards.add(reward);
                }
            }
            return rewards;
        }

        ConfigurationSection rewardsSection = boxSection.getConfigurationSection("rewards");
        if (rewardsSection == null) {
            return rewards;
        }
        for (String rewardId : rewardsSection.getKeys(false)) {
            ConfigurationSection rewardSection = rewardsSection.getConfigurationSection(rewardId);
            if (rewardSection == null) {
                continue;
            }
            Reward reward = parseRewardSection(rewardSection, rewardId);
            if (reward != null) {
                rewards.add(reward);
            }
        }
        return rewards;
    }

    private Reward parseRewardMap(Map<?, ?> map, String fallbackId) {
        String id = asString(map.get("id"), fallbackId);
        Rarity rarity = Rarity.fromString(asString(map.get("rarity"), "COMMON"));
        double chance = Math.max(0.0D, asDouble(map.get("chance"), 1.0D));
        Material material = parseMaterial(asString(map.get("material"), "STONE"), Material.STONE);
        int amount = Math.max(1, asInt(map.get("amount"), 1));
        String name = asString(map.get("name"), "&f" + id);
        List<String> lore = asStringList(map.get("lore"));
        List<String> commands = asStringList(map.get("commands"));
        return new Reward(id, rarity, chance, material, amount, name, lore, commands);
    }

    private Reward parseRewardSection(ConfigurationSection section, String id) {
        Rarity rarity = Rarity.fromString(section.getString("rarity", "COMMON"));
        double chance = Math.max(0.0D, section.getDouble("chance", 1.0D));
        Material material = parseMaterial(section.getString("material", "STONE"), Material.STONE);
        int amount = Math.max(1, section.getInt("amount", 1));
        String name = section.getString("name", "&f" + id);
        List<String> lore = section.getStringList("lore");
        List<String> commands = section.getStringList("commands");
        return new Reward(id, rarity, chance, material, amount, name, lore, commands);
    }

    private String asString(Object value, String fallback) {
        return value == null ? fallback : String.valueOf(value);
    }

    private int asInt(Object value, int fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception ex) {
            return fallback;
        }
    }

    private double asDouble(Object value, double fallback) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception ex) {
            return fallback;
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> asStringList(Object value) {
        if (value instanceof List<?> list) {
            List<String> output = new ArrayList<>();
            for (Object entry : list) {
                output.add(String.valueOf(entry));
            }
            return output;
        }
        return Collections.emptyList();
    }

    private Material parseMaterial(String raw, Material fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Material.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    public Collection<LootBoxType> getBoxTypes() {
        return boxes.values();
    }

    public LootBoxType getBoxType(String id) {
        if (id == null) {
            return null;
        }
        return boxes.get(id.toLowerCase(Locale.ROOT));
    }

    public Reward rollReward(LootBoxType boxType) {
        if (boxType == null || boxType.getRewards().isEmpty()) {
            return null;
        }

        Map<Rarity, Double> rarityWeights = boxType.getRarityWeights();
        if (!rarityWeights.isEmpty()) {
            Rarity selectedRarity = weightedRarity(rarityWeights);
            if (selectedRarity != null) {
                List<Reward> rewardsByRarity = boxType.getRewardsByRarity(selectedRarity);
                if (!rewardsByRarity.isEmpty()) {
                    return weightedReward(rewardsByRarity);
                }
            }
        }
        return weightedReward(boxType.getRewards());
    }

    public Reward randomPreviewReward(LootBoxType boxType) {
        if (boxType == null || boxType.getRewards().isEmpty()) {
            return null;
        }
        return weightedReward(boxType.getRewards());
    }

    private Rarity weightedRarity(Map<Rarity, Double> rarityWeights) {
        double total = 0.0D;
        for (double weight : rarityWeights.values()) {
            if (weight > 0.0D) {
                total += weight;
            }
        }
        if (total <= 0.0D) {
            return null;
        }
        double roll = ThreadLocalRandom.current().nextDouble(total);
        double current = 0.0D;
        for (Map.Entry<Rarity, Double> entry : rarityWeights.entrySet()) {
            if (entry.getValue() <= 0.0D) {
                continue;
            }
            current += entry.getValue();
            if (roll <= current) {
                return entry.getKey();
            }
        }
        return null;
    }

    private Reward weightedReward(List<Reward> rewards) {
        if (rewards.isEmpty()) {
            return null;
        }
        double total = 0.0D;
        for (Reward reward : rewards) {
            if (reward.getChance() > 0.0D) {
                total += reward.getChance();
            }
        }
        if (total <= 0.0D) {
            return rewards.get(ThreadLocalRandom.current().nextInt(rewards.size()));
        }
        double roll = ThreadLocalRandom.current().nextDouble(total);
        double current = 0.0D;
        for (Reward reward : rewards) {
            if (reward.getChance() <= 0.0D) {
                continue;
            }
            current += reward.getChance();
            if (roll <= current) {
                return reward;
            }
        }
        return rewards.get(rewards.size() - 1);
    }
}
