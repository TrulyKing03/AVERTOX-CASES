package com.avertox.cases.ui;

import com.avertox.cases.AvertoxCasesPlugin;
import com.avertox.cases.model.LootBoxType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.entity.Player;

public final class ShopMenu {
    private final AvertoxCasesPlugin plugin;

    public ShopMenu(AvertoxCasesPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        List<LootBoxType> boxes = new ArrayList<>(plugin.getLootBoxService().getBoxTypes());
        int size = Math.max(9, ((boxes.size() + 8) / 9) * 9);
        size = Math.min(54, size);

        String titleRaw = plugin.getPluginConfig().getMessage("shop-title");
        if (titleRaw == null || titleRaw.isBlank()) {
            titleRaw = "&8Loot Box Shop";
        }
        Inventory inventory = Bukkit.createInventory(new Holder(), size, plugin.color(titleRaw));

        for (int i = 0; i < boxes.size() && i < size; i++) {
            LootBoxType box = boxes.get(i);
            int owned = plugin.getCaseDataStore().getCases(player.getUniqueId(), box.getId());
            inventory.setItem(i, box.createShopIcon(owned, plugin.getShopBoxKey()));
        }

        player.openInventory(inventory);
    }

    public boolean isShop(Inventory inventory) {
        return inventory != null && inventory.getHolder() instanceof Holder;
    }

    public void handleClick(Player player, ItemStack item) {
        if (item == null) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        String boxId = meta.getPersistentDataContainer().get(plugin.getShopBoxKey(), PersistentDataType.STRING);
        if (boxId == null || boxId.isBlank()) {
            return;
        }
        LootBoxType box = plugin.getLootBoxService().getBoxType(boxId.toLowerCase(Locale.ROOT));
        if (box == null) {
            return;
        }

        if (!plugin.getEconomyService().isAvailable()) {
            plugin.send(player, "no-economy");
            return;
        }

        if (!plugin.getEconomyService().has(player, box.getCost())) {
            plugin.send(player, "not-enough-money", Map.of("cost", plugin.money(box.getCost())));
            return;
        }

        if (!plugin.getEconomyService().withdraw(player, box.getCost())) {
            plugin.send(player, "purchase-failed");
            return;
        }

        plugin.getCaseDataStore().addCases(player.getUniqueId(), box.getId(), 1);
        plugin.send(
            player,
            "purchased-box",
            Map.of(
                "amount", "1",
                "box", plugin.plainBoxName(box),
                "cost", plugin.money(box.getCost())
            )
        );

        if (!plugin.getOpeningManager().startOpening(player, box)) {
            open(player);
        }
    }

    public static final class Holder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}
