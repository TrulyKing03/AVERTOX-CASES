package com.avertox.cases.model;

import com.avertox.cases.util.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class Reward {
    private final String id;
    private final Rarity rarity;
    private final double chance;
    private final Material material;
    private final int amount;
    private final String displayName;
    private final List<String> lore;
    private final List<String> commands;

    public Reward(
        String id,
        Rarity rarity,
        double chance,
        Material material,
        int amount,
        String displayName,
        List<String> lore,
        List<String> commands
    ) {
        this.id = id;
        this.rarity = rarity;
        this.chance = chance;
        this.material = material;
        this.amount = amount;
        this.displayName = displayName;
        this.lore = lore;
        this.commands = commands;
    }

    public String getId() {
        return id;
    }

    public Rarity getRarity() {
        return rarity;
    }

    public double getChance() {
        return chance;
    }

    public Material getMaterial() {
        return material;
    }

    public int getAmount() {
        return amount;
    }

    public String getDisplayName() {
        if (displayName == null || displayName.isBlank()) {
            return "&f" + Text.prettyMaterial(material);
        }
        return displayName;
    }

    public ItemStack createDisplayItem(boolean includeDropDetails) {
        ItemStack stack = new ItemStack(material, Math.max(1, amount));
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Text.color(getDisplayName()));
            List<String> finalLore = new ArrayList<>();
            for (String line : lore) {
                finalLore.add(Text.color(line));
            }
            if (includeDropDetails) {
                if (!finalLore.isEmpty()) {
                    finalLore.add("");
                }
                finalLore.add(Text.color("&7Rarity: " + rarity.getColoredName()));
                finalLore.add(Text.color("&7Weight: &f" + chance));
            }
            meta.setLore(finalLore);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public void grant(JavaPlugin plugin, Player player, String boxName) {
        if (material != Material.AIR && amount > 0) {
            ItemStack rewardItem = createDisplayItem(false);
            rewardItem.setAmount(Math.max(1, amount));
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(rewardItem);
            if (!overflow.isEmpty()) {
                for (ItemStack item : overflow.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), item);
                }
            }
        }

        String parsedName = Text.stripColors(getDisplayName());
        String parsedRarity = Text.stripColors(rarity.getColoredName());
        Map<String, String> placeholders = Map.of(
            "player", player.getName(),
            "item", parsedName,
            "rarity", parsedRarity,
            "box", Text.stripColors(boxName),
            "amount", String.valueOf(amount)
        );
        for (String command : commands) {
            String parsed = Text.placeholders(command, placeholders).trim();
            if (parsed.startsWith("/")) {
                parsed = parsed.substring(1);
            }
            if (!parsed.isEmpty()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
            }
        }
    }
}
