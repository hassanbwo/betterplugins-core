package de.betterplugins.core;

import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * One-time tips: a short hint that explains a hidden control (e.g. "sneak + right-click"), shown to every player
 * only once. Which tips a player has seen is saved in the player file, so it survives restarts and reinstalls.
 */
public final class Tips {

    private Tips() {
    }

    /**
     * Shows the tip if the player has not seen it yet. Returns true if it was shown. Must run on the player's
     * thread (Folia). Empty messages are never shown (a tip can be turned off by leaving its text empty).
     */
    public static boolean showOnce(Plugin plugin, Player player, String id, Component message) {
        if (player == null || message == null || message.equals(Component.empty())) return false;
        NamespacedKey key = new NamespacedKey(plugin, "tip_" + id);
        if (player.getPersistentDataContainer().has(key, PersistentDataType.BYTE)) return false;
        player.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        player.sendMessage(message);
        return true;
    }

    /** True if the player has already seen this tip. */
    public static boolean seen(Plugin plugin, Player player, String id) {
        return player.getPersistentDataContainer().has(new NamespacedKey(plugin, "tip_" + id), PersistentDataType.BYTE);
    }
}
