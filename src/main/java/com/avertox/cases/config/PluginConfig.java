package com.avertox.cases.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

public final class PluginConfig {
    private final String prefix;
    private final Map<String, String> messages;
    private final int animationSteps;
    private final long baseDelayTicks;
    private final int slowStartStep;
    private final double slowIncrement;
    private final long revealDelayTicks;
    private final String animationTitle;
    private final SoundSpec startSound;
    private final SoundSpec spinSound;
    private final SoundSpec revealSound;
    private final SoundSpec musicSound;
    private final int musicRepeatTicks;
    private final boolean fireworkEnabled;
    private final int fireworkPower;
    private final List<Color> fireworkColors;

    public PluginConfig(FileConfiguration config) {
        this.prefix = config.getString("messages.prefix", "&6Cases &8| &r");
        this.messages = loadMessages(config.getConfigurationSection("messages"));
        this.animationSteps = Math.max(10, config.getInt("animation.steps", 56));
        this.baseDelayTicks = Math.max(1L, config.getLong("animation.base-delay-ticks", 1L));
        this.slowStartStep = Math.max(1, config.getInt("animation.slow-start-step", 34));
        this.slowIncrement = Math.max(0.0D, config.getDouble("animation.slow-increment", 0.24D));
        this.revealDelayTicks = Math.max(1L, config.getLong("animation.reveal-delay-ticks", 30L));
        this.animationTitle = config.getString("animation.title", "&8Opening %box%");
        this.startSound = readSound(config, "sounds.start");
        this.spinSound = readSound(config, "sounds.spin");
        this.revealSound = readSound(config, "sounds.reveal");
        this.musicSound = readSound(config, "sounds.music");
        this.musicRepeatTicks = Math.max(20, config.getInt("sounds.music.repeat-every-ticks", 100));
        this.fireworkEnabled = config.getBoolean("effects.firework.enabled", true);
        this.fireworkPower = Math.max(0, config.getInt("effects.firework.power", 1));
        this.fireworkColors = parseColors(config.getStringList("effects.firework.colors"));
    }

    private Map<String, String> loadMessages(ConfigurationSection section) {
        Map<String, String> map = new HashMap<>();
        if (section == null) {
            return map;
        }
        for (String key : section.getKeys(true)) {
            if (!section.isString(key)) {
                continue;
            }
            map.put(key, section.getString(key, ""));
        }
        return map;
    }

    private SoundSpec readSound(FileConfiguration config, String path) {
        return SoundSpec.fromConfig(
            config.getString(path + ".sound", ""),
            config.getDouble(path + ".volume", 1.0D),
            config.getDouble(path + ".pitch", 1.0D)
        );
    }

    private List<Color> parseColors(List<String> entries) {
        List<Color> colors = new ArrayList<>();
        for (String entry : entries) {
            Color parsed = parseColor(entry);
            if (parsed != null) {
                colors.add(parsed);
            }
        }
        if (colors.isEmpty()) {
            colors.add(Color.ORANGE);
            colors.add(Color.RED);
            colors.add(Color.BLUE);
        }
        return colors;
    }

    private Color parseColor(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String value = input.trim();
        if (value.startsWith("#") && value.length() == 7) {
            try {
                int rgb = Integer.parseInt(value.substring(1), 16);
                return Color.fromRGB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return switch (value.toUpperCase(Locale.ROOT)) {
            case "WHITE" -> Color.WHITE;
            case "SILVER", "GRAY", "GREY" -> Color.GRAY;
            case "BLACK" -> Color.BLACK;
            case "RED" -> Color.RED;
            case "MAROON" -> Color.MAROON;
            case "YELLOW", "GOLD" -> Color.YELLOW;
            case "LIME", "GREEN" -> Color.LIME;
            case "OLIVE" -> Color.OLIVE;
            case "AQUA", "CYAN", "TEAL" -> Color.AQUA;
            case "BLUE", "NAVY" -> Color.BLUE;
            case "FUCHSIA", "PURPLE", "MAGENTA" -> Color.FUCHSIA;
            case "ORANGE" -> Color.ORANGE;
            default -> null;
        };
    }

    public String getPrefix() {
        return prefix;
    }

    public String getMessage(String key) {
        return messages.getOrDefault(key, "");
    }

    public List<String> getUsageLines() {
        List<String> lines = new ArrayList<>();
        String raw = getMessage("usage");
        if (!raw.isEmpty()) {
            lines.add(raw);
        }
        return lines;
    }

    public int getAnimationSteps() {
        return animationSteps;
    }

    public long getBaseDelayTicks() {
        return baseDelayTicks;
    }

    public int getSlowStartStep() {
        return slowStartStep;
    }

    public double getSlowIncrement() {
        return slowIncrement;
    }

    public long getRevealDelayTicks() {
        return revealDelayTicks;
    }

    public String getAnimationTitle() {
        return animationTitle;
    }

    public SoundSpec getStartSound() {
        return startSound;
    }

    public SoundSpec getSpinSound() {
        return spinSound;
    }

    public SoundSpec getRevealSound() {
        return revealSound;
    }

    public SoundSpec getMusicSound() {
        return musicSound;
    }

    public int getMusicRepeatTicks() {
        return musicRepeatTicks;
    }

    public boolean isFireworkEnabled() {
        return fireworkEnabled;
    }

    public int getFireworkPower() {
        return fireworkPower;
    }

    public List<Color> getFireworkColors() {
        return fireworkColors;
    }
}
