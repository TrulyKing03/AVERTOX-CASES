package com.avertox.cases.animation;

import com.avertox.cases.AvertoxCasesPlugin;
import com.avertox.cases.model.LootBoxType;
import com.avertox.cases.model.Reward;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;

public final class CaseOpeningManager {
    private final AvertoxCasesPlugin plugin;
    private final Map<UUID, CaseOpeningSession> active = new HashMap<>();

    public CaseOpeningManager(AvertoxCasesPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean startOpening(Player player, LootBoxType boxType) {
        UUID uuid = player.getUniqueId();
        if (active.containsKey(uuid)) {
            plugin.send(player, "opening-already");
            return false;
        }

        if (!plugin.getCaseDataStore().removeCases(uuid, boxType.getId(), 1)) {
            plugin.send(player, "not-enough-boxes", Map.of("box", plugin.plainBoxName(boxType)));
            return false;
        }

        Reward winning = plugin.getLootBoxService().rollReward(boxType);
        if (winning == null) {
            plugin.getCaseDataStore().addCases(uuid, boxType.getId(), 1);
            plugin.getLogger().warning("Could not roll reward for box: " + boxType.getId());
            return false;
        }

        CaseOpeningSession session = new CaseOpeningSession(plugin, player.getUniqueId(), boxType, winning, () -> {
            active.remove(uuid);
        });
        active.put(uuid, session);
        session.start();
        return true;
    }

    public CaseOpeningSession getSession(UUID uuid) {
        return active.get(uuid);
    }

    public boolean isOpening(UUID uuid) {
        return active.containsKey(uuid);
    }

    public void cancel(UUID uuid, boolean refundBox) {
        CaseOpeningSession session = active.remove(uuid);
        if (session == null) {
            return;
        }
        session.cancel();
        if (refundBox) {
            plugin.getCaseDataStore().addCases(uuid, session.getBoxType().getId(), 1);
        }
    }

    public void shutdown() {
        for (UUID uuid : new ArrayList<>(active.keySet())) {
            cancel(uuid, true);
        }
    }
}
