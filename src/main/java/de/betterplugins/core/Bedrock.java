package de.betterplugins.core;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Finds Bedrock players that join through Geyser or Floodgate. Both are optional and only used through
 * reflection, so no plugin needs them as a dependency. Without Geyser and Floodgate nobody is a Bedrock player.
 * The answer is cached per player - call {@link #forget(UUID)} when the player quits.
 */
public final class Bedrock {

    private static final Map<UUID, Boolean> CACHE = new ConcurrentHashMap<>();
    private static volatile Lookup floodgate;
    private static volatile Lookup geyser;
    private static volatile boolean searched;
    private static volatile long searchedAt;

    private Bedrock() {
    }

    /** True if Geyser or Floodgate is installed (Bedrock players can join). */
    public static boolean available() {
        search();
        return floodgate != null || geyser != null;
    }

    /** True if the player plays Minecraft Bedrock Edition (Geyser / Floodgate). */
    public static boolean isBedrock(Player player) {
        return player != null && isBedrock(player.getUniqueId());
    }

    /** True if the player with this UUID plays Minecraft Bedrock Edition (Geyser / Floodgate). */
    public static boolean isBedrock(UUID uuid) {
        if (uuid == null || !available()) return false;
        Boolean cached = CACHE.get(uuid);
        if (cached != null) return cached;
        boolean bedrock = (floodgate != null && floodgate.test(uuid)) || (geyser != null && geyser.test(uuid));
        // only cache players that are online - before the login is done Geyser may not know them yet
        if (Bukkit.getPlayer(uuid) != null) CACHE.put(uuid, bedrock);
        return bedrock;
    }

    /** Forgets the cached answer (call it when the player quits). */
    public static void forget(UUID uuid) {
        if (uuid != null) CACHE.remove(uuid);
    }

    /** Searches Geyser / Floodgate again, e.g. after one of them was enabled later. */
    public static void reset() {
        searched = false;
        floodgate = null;
        geyser = null;
        CACHE.clear();
    }

    private static void search() {
        // nothing found yet: search again now and then (Geyser may be enabled after the plugin that asks)
        if (searched && (floodgate != null || geyser != null || System.currentTimeMillis() - searchedAt < 30_000)) return;
        synchronized (Bedrock.class) {
            if (searched && (floodgate != null || geyser != null || System.currentTimeMillis() - searchedAt < 30_000)) return;
            floodgate = lookup("floodgate", "org.geysermc.floodgate.api.FloodgateApi", "getInstance", "isFloodgatePlayer");
            geyser = lookup("Geyser-Spigot", "org.geysermc.geyser.api.GeyserApi", "api", "isBedrockPlayer");
            searchedAt = System.currentTimeMillis();
            searched = true;
        }
    }

    private static Lookup lookup(String pluginName, String apiClass, String instanceMethod, String testMethod) {
        try {
            Plugin plugin = Bukkit.getPluginManager().getPlugin(pluginName);
            if (plugin == null || !plugin.isEnabled()) return null;
            Class<?> type = Class.forName(apiClass, true, plugin.getClass().getClassLoader());
            Object api = type.getMethod(instanceMethod).invoke(null);
            if (api == null) return null;
            Method test = type.getMethod(testMethod, UUID.class);
            return new Lookup(api, test);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    private record Lookup(Object api, Method method) {
        boolean test(UUID uuid) {
            try {
                return Boolean.TRUE.equals(method.invoke(api, uuid));
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }
    }
}
