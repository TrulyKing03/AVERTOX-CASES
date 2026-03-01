package com.avertox.cases.config;

import java.util.Locale;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public final class SoundSpec {
    private final Sound sound;
    private final float volume;
    private final float pitch;

    private SoundSpec(Sound sound, float volume, float pitch) {
        this.sound = sound;
        this.volume = volume;
        this.pitch = pitch;
    }

    public static SoundSpec fromConfig(String soundName, double volume, double pitch) {
        if (soundName == null || soundName.isBlank()) {
            return disabled();
        }
        Sound parsed;
        try {
            parsed = Sound.valueOf(soundName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            parsed = null;
        }
        return new SoundSpec(parsed, (float) volume, (float) pitch);
    }

    public static SoundSpec disabled() {
        return new SoundSpec(null, 0.0F, 0.0F);
    }

    public boolean isEnabled() {
        return sound != null;
    }

    public void play(Player player) {
        if (sound == null) {
            return;
        }
        player.playSound(player.getLocation(), sound, volume, pitch);
    }

    public void stop(Player player) {
        if (sound == null) {
            return;
        }
        player.stopSound(sound);
    }
}
