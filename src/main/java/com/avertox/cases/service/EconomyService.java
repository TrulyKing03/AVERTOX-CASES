package com.avertox.cases.service;

import com.avertox.cases.AvertoxCasesPlugin;
import java.lang.reflect.Method;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class EconomyService {
    private final AvertoxCasesPlugin plugin;
    private Class<?> economyClass;
    private Object economyProvider;

    public EconomyService(AvertoxCasesPlugin plugin) {
        this.plugin = plugin;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public boolean setup() {
        economyProvider = null;
        economyClass = null;
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        try {
            economyClass = Class.forName("net.milkbowl.vault.economy.Economy");
            RegisteredServiceProvider<?> registration =
                plugin.getServer().getServicesManager().getRegistration((Class) economyClass);
            if (registration == null) {
                return false;
            }
            economyProvider = registration.getProvider();
            return economyProvider != null;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    public boolean isAvailable() {
        return economyProvider != null;
    }

    public boolean has(Player player, double amount) {
        Object result = call("has", new Class<?>[]{org.bukkit.OfflinePlayer.class, double.class}, player, amount);
        if (result instanceof Boolean value) {
            return value;
        }
        result = call("has", new Class<?>[]{String.class, double.class}, player.getName(), amount);
        return result instanceof Boolean value && value;
    }

    public boolean withdraw(Player player, double amount) {
        Object response = call(
            "withdrawPlayer",
            new Class<?>[]{org.bukkit.OfflinePlayer.class, double.class},
            player,
            amount
        );
        if (response == null) {
            response = call("withdrawPlayer", new Class<?>[]{String.class, double.class}, player.getName(), amount);
        }
        if (response == null) {
            return false;
        }
        try {
            Method successMethod = response.getClass().getMethod("transactionSuccess");
            Object result = successMethod.invoke(response);
            return result instanceof Boolean value && value;
        } catch (Exception ex) {
            return false;
        }
    }

    public double balance(Player player) {
        Object value = call("getBalance", new Class<?>[]{org.bukkit.OfflinePlayer.class}, player);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        value = call("getBalance", new Class<?>[]{String.class}, player.getName());
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return 0.0D;
    }

    private Object call(String methodName, Class<?>[] parameterTypes, Object... args) {
        if (economyProvider == null || economyClass == null) {
            return null;
        }
        try {
            Method method = economyClass.getMethod(methodName, parameterTypes);
            return method.invoke(economyProvider, args);
        } catch (Exception ex) {
            return null;
        }
    }
}
