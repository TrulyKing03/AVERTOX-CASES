package com.avertox.cases.service;

import com.avertox.cases.AvertoxCasesPlugin;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public final class CaseDataStore {
    private final AvertoxCasesPlugin plugin;
    private final Map<UUID, Map<String, Integer>> counts = new HashMap<>();
    private final File file;

    public CaseDataStore(AvertoxCasesPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public synchronized void load() {
        counts.clear();
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().warning("Failed to create plugin data directory.");
        }

        if (!file.exists()) {
            save();
            return;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection players = config.getConfigurationSection("players");
        if (players == null) {
            return;
        }

        for (String uuidKey : players.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(uuidKey);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            ConfigurationSection boxes = players.getConfigurationSection(uuidKey + ".boxes");
            if (boxes == null) {
                continue;
            }
            Map<String, Integer> playerData = new HashMap<>();
            for (String boxId : boxes.getKeys(false)) {
                int amount = Math.max(0, boxes.getInt(boxId, 0));
                if (amount > 0) {
                    playerData.put(boxId.toLowerCase(Locale.ROOT), amount);
                }
            }
            if (!playerData.isEmpty()) {
                counts.put(uuid, playerData);
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration config = new YamlConfiguration();
        for (Map.Entry<UUID, Map<String, Integer>> entry : counts.entrySet()) {
            String base = "players." + entry.getKey() + ".boxes";
            for (Map.Entry<String, Integer> boxEntry : entry.getValue().entrySet()) {
                config.set(base + "." + boxEntry.getKey(), boxEntry.getValue());
            }
        }
        try {
            config.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save case data.", ex);
        }
    }

    public synchronized int getCases(UUID uuid, String boxId) {
        Map<String, Integer> player = counts.get(uuid);
        if (player == null) {
            return 0;
        }
        return player.getOrDefault(normalize(boxId), 0);
    }

    public synchronized Map<String, Integer> getCases(UUID uuid) {
        Map<String, Integer> player = counts.get(uuid);
        if (player == null) {
            return Map.of();
        }
        return new HashMap<>(player);
    }

    public synchronized void addCases(UUID uuid, String boxId, int amount) {
        if (amount <= 0) {
            return;
        }
        String normalized = normalize(boxId);
        Map<String, Integer> player = counts.computeIfAbsent(uuid, key -> new HashMap<>());
        player.merge(normalized, amount, Integer::sum);
        save();
    }

    public synchronized boolean removeCases(UUID uuid, String boxId, int amount) {
        if (amount <= 0) {
            return true;
        }
        String normalized = normalize(boxId);
        Map<String, Integer> player = counts.get(uuid);
        if (player == null) {
            return false;
        }
        int current = player.getOrDefault(normalized, 0);
        if (current < amount) {
            return false;
        }
        int updated = current - amount;
        if (updated <= 0) {
            player.remove(normalized);
        } else {
            player.put(normalized, updated);
        }
        if (player.isEmpty()) {
            counts.remove(uuid);
        }
        save();
        return true;
    }

    private String normalize(String boxId) {
        return boxId.toLowerCase(Locale.ROOT);
    }
}
