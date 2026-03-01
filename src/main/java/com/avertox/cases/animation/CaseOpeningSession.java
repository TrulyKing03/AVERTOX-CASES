package com.avertox.cases.animation;

import com.avertox.cases.AvertoxCasesPlugin;
import com.avertox.cases.config.PluginConfig;
import com.avertox.cases.config.SoundSpec;
import com.avertox.cases.model.LootBoxType;
import com.avertox.cases.model.Reward;
import com.avertox.cases.util.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

public final class CaseOpeningSession {
    private static final int REEL_START_SLOT = 9;
    private static final int REEL_SIZE = 9;
    private static final int REEL_CENTER_INDEX = 4;

    private final AvertoxCasesPlugin plugin;
    private final UUID playerId;
    private final LootBoxType boxType;
    private final Reward winningReward;
    private final Runnable finishCallback;
    private final Inventory inventory;
    private final List<Reward> sequence = new ArrayList<>();
    private final SoundSpec musicSound;
    private final int musicRepeatTicks;

    private BukkitTask musicTask;
    private boolean completed;
    private boolean cleanedUp;

    public CaseOpeningSession(
        AvertoxCasesPlugin plugin,
        UUID playerId,
        LootBoxType boxType,
        Reward winningReward,
        Runnable finishCallback
    ) {
        this.plugin = plugin;
        this.playerId = playerId;
        this.boxType = boxType;
        this.winningReward = winningReward;
        this.finishCallback = finishCallback;
        PluginConfig config = plugin.getPluginConfig();
        this.musicSound = config.getMusicSound();
        this.musicRepeatTicks = config.getMusicRepeatTicks();

        String title = Text.placeholders(config.getAnimationTitle(), Map.of(
            "box", Text.stripColors(plugin.color(boxType.getDisplayName()))
        ));
        this.inventory = Bukkit.createInventory(null, 27, plugin.color(title));
        prepareSequence();
        prepareFrame();
    }

    public void start() {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            cleanup();
            return;
        }

        player.openInventory(inventory);
        plugin.broadcast(
            "open-start",
            Map.of(
                "player", player.getName(),
                "box", plugin.color(boxType.getDisplayName())
            )
        );
        plugin.getPluginConfig().getStartSound().play(player);
        startMusic();
        runStep(0, 0L);
    }

    public LootBoxType getBoxType() {
        return boxType;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void cancel() {
        if (completed) {
            return;
        }
        completed = true;
        stopMusic();
        cleanup();
    }

    private void prepareSequence() {
        PluginConfig config = plugin.getPluginConfig();
        int required = config.getAnimationSteps() + REEL_SIZE + 1;
        for (int i = 0; i < required; i++) {
            Reward preview = plugin.getLootBoxService().randomPreviewReward(boxType);
            if (preview == null) {
                preview = winningReward;
            }
            sequence.add(preview);
        }
        int winnerIndex = config.getAnimationSteps() + REEL_CENTER_INDEX;
        if (winnerIndex >= 0 && winnerIndex < sequence.size()) {
            sequence.set(winnerIndex, winningReward);
        }
    }

    private void prepareFrame() {
        ItemStack filler = createFillerPane();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
        ItemStack pointer = new ItemStack(Material.SPECTRAL_ARROW);
        ItemMeta pointerMeta = pointer.getItemMeta();
        if (pointerMeta != null) {
            pointerMeta.setDisplayName(plugin.color("&eWinning Slot"));
            pointer.setItemMeta(pointerMeta);
        }
        inventory.setItem(4, pointer);
        inventory.setItem(22, pointer.clone());
    }

    private ItemStack createFillerPane() {
        ItemStack pane = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            pane.setItemMeta(meta);
        }
        return pane;
    }

    private void renderStep(int index) {
        for (int i = 0; i < REEL_SIZE; i++) {
            int sequenceIndex = index + i;
            if (sequenceIndex < 0 || sequenceIndex >= sequence.size()) {
                continue;
            }
            Reward reward = sequence.get(sequenceIndex);
            inventory.setItem(REEL_START_SLOT + i, reward.createDisplayItem(true));
        }
    }

    private void runStep(int step, long delay) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (completed) {
                return;
            }
            Player player = Bukkit.getPlayer(playerId);
            if (player == null) {
                cancel();
                return;
            }
            if (player.getOpenInventory().getTopInventory() != inventory) {
                player.openInventory(inventory);
            }

            renderStep(step);
            if (step % 2 == 0) {
                plugin.getPluginConfig().getSpinSound().play(player);
            }

            if (step >= plugin.getPluginConfig().getAnimationSteps()) {
                reveal(player);
                return;
            }
            long nextDelay = computeDelay(step + 1);
            runStep(step + 1, nextDelay);
        }, delay);
    }

    private long computeDelay(int step) {
        PluginConfig config = plugin.getPluginConfig();
        long base = config.getBaseDelayTicks();
        if (step <= config.getSlowStartStep()) {
            return base;
        }
        double extra = (step - config.getSlowStartStep()) * config.getSlowIncrement();
        return Math.max(1L, Math.round(base + extra));
    }

    private void reveal(Player player) {
        completed = true;
        stopMusic();
        plugin.getPluginConfig().getRevealSound().play(player);
        winningReward.grant(plugin, player, plugin.plainBoxName(boxType));

        plugin.broadcast(
            "open-complete",
            Map.of(
                "player", player.getName(),
                "item", plugin.color(winningReward.getDisplayName()),
                "rarity", plugin.color(winningReward.getRarity().getColoredName()),
                "box", plugin.color(boxType.getDisplayName())
            )
        );

        launchFirework(player);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && player.getOpenInventory().getTopInventory() == inventory) {
                player.closeInventory();
            }
            cleanup();
        }, plugin.getPluginConfig().getRevealDelayTicks());
    }

    private void launchFirework(Player player) {
        PluginConfig config = plugin.getPluginConfig();
        if (!config.isFireworkEnabled()) {
            return;
        }

        Firework firework = player.getWorld().spawn(player.getLocation().add(0, 1, 0), Firework.class);
        FireworkMeta meta = firework.getFireworkMeta();
        FireworkEffect.Builder builder = FireworkEffect.builder()
            .with(FireworkEffect.Type.BALL_LARGE)
            .trail(true)
            .flicker(true);

        for (Color color : config.getFireworkColors()) {
            builder.withColor(color);
        }
        builder.withFade(Color.WHITE);
        meta.addEffect(builder.build());
        meta.setPower(config.getFireworkPower());
        firework.setFireworkMeta(meta);
    }

    private void startMusic() {
        if (!musicSound.isEnabled()) {
            return;
        }
        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            musicSound.stop(player);
            musicSound.play(player);
        }
        if (musicRepeatTicks <= 0) {
            return;
        }
        musicTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (completed) {
                stopMusic();
                return;
            }
            Player current = Bukkit.getPlayer(playerId);
            if (current == null) {
                stopMusic();
                return;
            }
            musicSound.stop(current);
            musicSound.play(current);
        }, musicRepeatTicks, musicRepeatTicks);
    }

    private void stopMusic() {
        if (musicTask != null) {
            musicTask.cancel();
            musicTask = null;
        }
        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            musicSound.stop(player);
        }
    }

    private void cleanup() {
        if (cleanedUp) {
            return;
        }
        cleanedUp = true;
        finishCallback.run();
    }
}
