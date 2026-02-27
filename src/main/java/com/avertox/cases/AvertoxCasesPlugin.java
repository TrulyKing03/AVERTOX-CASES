package com.avertox.cases;

import com.avertox.cases.animation.CaseOpeningManager;
import com.avertox.cases.command.CasesCommand;
import com.avertox.cases.config.PluginConfig;
import com.avertox.cases.listener.CaseUiListener;
import com.avertox.cases.model.LootBoxType;
import com.avertox.cases.service.CaseDataStore;
import com.avertox.cases.service.EconomyService;
import com.avertox.cases.service.LootBoxService;
import com.avertox.cases.ui.ShopMenu;
import com.avertox.cases.util.Text;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class AvertoxCasesPlugin extends JavaPlugin {
    private PluginConfig pluginConfig;
    private LootBoxService lootBoxService;
    private CaseDataStore caseDataStore;
    private EconomyService economyService;
    private ShopMenu shopMenu;
    private CaseOpeningManager openingManager;
    private NamespacedKey shopBoxKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        pluginConfig = new PluginConfig(getConfig());
        lootBoxService = new LootBoxService(this);
        lootBoxService.loadFromConfig(getConfig());
        caseDataStore = new CaseDataStore(this);
        caseDataStore.load();
        economyService = new EconomyService(this);
        economyService.setup();
        shopBoxKey = new NamespacedKey(this, "shop-box-id");
        shopMenu = new ShopMenu(this);
        openingManager = new CaseOpeningManager(this);

        PluginCommand command = getCommand("cases");
        if (command != null) {
            CasesCommand casesCommand = new CasesCommand(this);
            command.setExecutor(casesCommand);
            command.setTabCompleter(casesCommand);
        }
        getServer().getPluginManager().registerEvents(new CaseUiListener(this), this);
        getLogger().info("AvertoxCases enabled.");
    }

    @Override
    public void onDisable() {
        if (openingManager != null) {
            openingManager.shutdown();
        }
        if (caseDataStore != null) {
            caseDataStore.save();
        }
    }

    public void reloadPluginState() {
        reloadConfig();
        pluginConfig = new PluginConfig(getConfig());
        lootBoxService.loadFromConfig(getConfig());
        economyService.setup();
        shopMenu = new ShopMenu(this);
    }

    public PluginConfig getPluginConfig() {
        return pluginConfig;
    }

    public LootBoxService getLootBoxService() {
        return lootBoxService;
    }

    public CaseDataStore getCaseDataStore() {
        return caseDataStore;
    }

    public EconomyService getEconomyService() {
        return economyService;
    }

    public ShopMenu getShopMenu() {
        return shopMenu;
    }

    public CaseOpeningManager getOpeningManager() {
        return openingManager;
    }

    public NamespacedKey getShopBoxKey() {
        return shopBoxKey;
    }

    public String color(String raw) {
        return Text.color(raw);
    }

    public String money(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    public String plainBoxName(LootBoxType boxType) {
        return Text.stripColors(color(boxType.getDisplayName()));
    }

    public void send(CommandSender sender, String messageKey) {
        send(sender, messageKey, Map.of());
    }

    public void send(CommandSender sender, String messageKey, Map<String, String> placeholders) {
        String raw = pluginConfig.getMessage(messageKey);
        if (raw == null || raw.isBlank()) {
            return;
        }
        String parsed = Text.placeholders(raw, placeholders);
        sender.sendMessage(color(pluginConfig.getPrefix() + parsed));
    }

    public void broadcast(String messageKey, Map<String, String> placeholders) {
        String raw = pluginConfig.getMessage(messageKey);
        if (raw == null || raw.isBlank()) {
            return;
        }
        String parsed = Text.placeholders(raw, placeholders);
        Bukkit.broadcastMessage(color(pluginConfig.getPrefix() + parsed));
    }
}
