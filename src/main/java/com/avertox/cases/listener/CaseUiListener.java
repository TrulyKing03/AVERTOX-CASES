package com.avertox.cases.listener;

import com.avertox.cases.AvertoxCasesPlugin;
import com.avertox.cases.animation.CaseOpeningSession;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;

public final class CaseUiListener implements Listener {
    private final AvertoxCasesPlugin plugin;

    public CaseUiListener(AvertoxCasesPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        if (plugin.getShopMenu().isShop(top)) {
            event.setCancelled(true);
            if (event.getClickedInventory() == top) {
                plugin.getShopMenu().handleClick(player, event.getCurrentItem());
            }
            return;
        }

        CaseOpeningSession session = plugin.getOpeningManager().getSession(player.getUniqueId());
        if (session != null && top == session.getInventory()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        CaseOpeningSession session = plugin.getOpeningManager().getSession(player.getUniqueId());
        if (session == null || session.isCompleted()) {
            return;
        }
        if (event.getInventory() != session.getInventory()) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            CaseOpeningSession current = plugin.getOpeningManager().getSession(player.getUniqueId());
            if (current == session && !current.isCompleted()) {
                player.openInventory(current.getInventory());
            }
        });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getOpeningManager().cancel(event.getPlayer().getUniqueId(), true);
    }

    @EventHandler
    public void onPlayerKick(PlayerKickEvent event) {
        plugin.getOpeningManager().cancel(event.getPlayer().getUniqueId(), true);
    }
}
