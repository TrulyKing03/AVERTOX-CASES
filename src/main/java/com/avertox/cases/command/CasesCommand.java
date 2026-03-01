package com.avertox.cases.command;

import com.avertox.cases.AvertoxCasesPlugin;
import com.avertox.cases.model.LootBoxType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class CasesCommand implements CommandExecutor, TabCompleter {
    private final AvertoxCasesPlugin plugin;

    public CasesCommand(AvertoxCasesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendUsage(sender, label);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "shop" -> {
                Player player = requirePlayer(sender);
                if (player == null) {
                    return true;
                }
                plugin.getShopMenu().open(player);
            }
            case "boxes" -> {
                Player player = requirePlayer(sender);
                if (player == null) {
                    return true;
                }
                sendOwnedBoxes(player);
            }
            case "buy" -> {
                Player player = requirePlayer(sender);
                if (player == null) {
                    return true;
                }
                handleBuy(player, args);
            }
            case "open" -> {
                Player player = requirePlayer(sender);
                if (player == null) {
                    return true;
                }
                handleOpen(player, args);
            }
            case "give" -> handleGive(sender, args);
            case "reload" -> handleReload(sender);
            default -> sendUsage(sender, label);
        }
        return true;
    }

    private void handleBuy(Player player, String[] args) {
        if (args.length < 2) {
            sendUsage(player, "cases");
            return;
        }
        LootBoxType box = plugin.getLootBoxService().getBoxType(args[1]);
        if (box == null) {
            plugin.send(player, "unknown-box", Map.of("box", args[1]));
            return;
        }

        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Integer.parseInt(args[2]);
            } catch (NumberFormatException ex) {
                amount = -1;
            }
        }
        if (amount <= 0) {
            plugin.send(player, "invalid-amount");
            return;
        }

        if (!plugin.getEconomyService().isAvailable()) {
            plugin.send(player, "no-economy");
            return;
        }

        double totalCost = box.getCost() * amount;
        if (!plugin.getEconomyService().has(player, totalCost)) {
            plugin.send(player, "not-enough-money", Map.of("cost", plugin.money(totalCost)));
            return;
        }

        if (!plugin.getEconomyService().withdraw(player, totalCost)) {
            plugin.send(player, "purchase-failed");
            return;
        }

        plugin.getCaseDataStore().addCases(player.getUniqueId(), box.getId(), amount);
        plugin.send(
            player,
            "purchased-box",
            Map.of(
                "amount", String.valueOf(amount),
                "box", plugin.plainBoxName(box),
                "cost", plugin.money(totalCost)
            )
        );

        if (amount == 1) {
            plugin.getOpeningManager().startOpening(player, box);
        }
    }

    private void handleOpen(Player player, String[] args) {
        if (args.length < 2) {
            sendUsage(player, "cases");
            return;
        }
        LootBoxType box = plugin.getLootBoxService().getBoxType(args[1]);
        if (box == null) {
            plugin.send(player, "unknown-box", Map.of("box", args[1]));
            return;
        }
        plugin.getOpeningManager().startOpening(player, box);
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("cases.admin")) {
            plugin.send(sender, "no-permission");
            return;
        }
        if (args.length < 3) {
            sendUsage(sender, "cases");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(plugin.color("&cPlayer not found."));
            return;
        }
        LootBoxType box = plugin.getLootBoxService().getBoxType(args[2]);
        if (box == null) {
            plugin.send(sender, "unknown-box", Map.of("box", args[2]));
            return;
        }
        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Integer.parseInt(args[3]);
            } catch (NumberFormatException ex) {
                amount = -1;
            }
        }
        if (amount <= 0) {
            plugin.send(sender, "invalid-amount");
            return;
        }
        plugin.getCaseDataStore().addCases(target.getUniqueId(), box.getId(), amount);
        plugin.send(
            sender,
            "received-box",
            Map.of(
                "amount", String.valueOf(amount),
                "box", plugin.plainBoxName(box)
            )
        );
        plugin.send(
            target,
            "received-box",
            Map.of(
                "amount", String.valueOf(amount),
                "box", plugin.plainBoxName(box)
            )
        );
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("cases.admin")) {
            plugin.send(sender, "no-permission");
            return;
        }
        plugin.reloadPluginState();
        plugin.send(sender, "reloaded");
    }

    private Player requirePlayer(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        plugin.send(sender, "players-only");
        return null;
    }

    private void sendOwnedBoxes(Player player) {
        player.sendMessage(plugin.color("&8&m--------------------------------"));
        player.sendMessage(plugin.color("&6Your Loot Boxes"));
        for (LootBoxType box : plugin.getLootBoxService().getBoxTypes()) {
            int count = plugin.getCaseDataStore().getCases(player.getUniqueId(), box.getId());
            player.sendMessage(plugin.color(
                box.getDisplayName() + " &7x&f" + count + " &8(&6$" + plugin.money(box.getCost()) + "&8)"
            ));
        }
        player.sendMessage(plugin.color("&8&m--------------------------------"));
    }

    private void sendUsage(CommandSender sender, String label) {
        List<String> lines = plugin.getConfig().getStringList("messages.usage");
        if (lines.isEmpty()) {
            sender.sendMessage(plugin.color("&7/" + label + " shop"));
            sender.sendMessage(plugin.color("&7/" + label + " boxes"));
            sender.sendMessage(plugin.color("&7/" + label + " buy <box> [amount]"));
            sender.sendMessage(plugin.color("&7/" + label + " open <box>"));
            return;
        }
        for (String line : lines) {
            sender.sendMessage(plugin.color(line));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subcommands = new ArrayList<>();
            subcommands.add("shop");
            subcommands.add("boxes");
            subcommands.add("buy");
            subcommands.add("open");
            if (sender.hasPermission("cases.admin")) {
                subcommands.add("give");
                subcommands.add("reload");
            }
            return filterStartsWith(subcommands, args[0]);
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("buy") || sub.equals("open")) {
                Collection<LootBoxType> boxes = plugin.getLootBoxService().getBoxTypes();
                List<String> ids = boxes.stream().map(LootBoxType::getId).collect(Collectors.toList());
                return filterStartsWith(ids, args[1]);
            }
            if (sub.equals("give") && sender.hasPermission("cases.admin")) {
                return filterStartsWith(
                    Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList()),
                    args[1]
                );
            }
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("give") && sender.hasPermission("cases.admin")) {
            Collection<LootBoxType> boxes = plugin.getLootBoxService().getBoxTypes();
            List<String> ids = boxes.stream().map(LootBoxType::getId).collect(Collectors.toList());
            return filterStartsWith(ids, args[2]);
        }
        return List.of();
    }

    private List<String> filterStartsWith(List<String> values, String input) {
        String token = input.toLowerCase(Locale.ROOT);
        List<String> output = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(token)) {
                output.add(value);
            }
        }
        return output;
    }
}
