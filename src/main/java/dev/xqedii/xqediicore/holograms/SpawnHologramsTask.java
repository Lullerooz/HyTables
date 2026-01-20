package dev.xqedii.xqediicore.holograms;

import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;

public class SpawnHologramsTask implements Runnable {
    private final int attempt;

    public SpawnHologramsTask(int attempt) {
        this.attempt = attempt;
    }

    @Override
    public void run() {
        World defaultWorld = Universe.get().getDefaultWorld();

        if (defaultWorld == null || !defaultWorld.isAlive()) {
            if (attempt < 10) {
                try {
                    Thread.sleep(1000);
                    new Thread(new SpawnHologramsTask(attempt + 1)).start();
                } catch (InterruptedException e) { }
            }
            return;
        }
        for (HologramData holo : HologramManager.getHolograms().values()) {
            HologramEntityUtil.spawnHologram(holo);
        }
    }
}