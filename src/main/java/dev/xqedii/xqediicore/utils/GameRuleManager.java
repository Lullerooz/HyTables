package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;

import java.util.concurrent.TimeUnit;

public class GameRuleManager {

    public static void start() {
        HytaleServer.SCHEDULED_EXECUTOR.scheduleAtFixedRate(GameRuleManager::applyAll, 0, 5, TimeUnit.SECONDS);
    }

    private static void applyAll() {
        for (World world : Universe.get().getWorlds().values()) {
            applyRules(world);
        }
    }

    public static void applyRules(World world) {
        String name = world.getName();
        DataManager dm = DataManager.getInstance();

        boolean doDaylight = dm.getGamerule(name, "doDaylightCycle");
        boolean pauseTime = !doDaylight;

        if (world.getWorldConfig().isGameTimePaused() != pauseTime) {
            world.getWorldConfig().setGameTimePaused(pauseTime);
            world.getWorldConfig().markChanged();
        }

        boolean doWeather = dm.getGamerule(name, "doWeatherCycle");
        String currentForced = world.getWorldConfig().getForcedWeather();

        if (!doWeather) {
            if (currentForced == null || !currentForced.equals("Zone1_Sunny")) {
                world.getWorldConfig().setForcedWeather("Zone1_Sunny");
                world.getWorldConfig().markChanged();
            }
        } else {
            if (currentForced != null) {
                world.getWorldConfig().setForcedWeather(null);
                world.getWorldConfig().markChanged();
            }
        }
    }
}