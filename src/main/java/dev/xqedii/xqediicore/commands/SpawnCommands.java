package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.server.core.asset.type.soundevent.config.SoundEvent;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.ParticleUtil;
import com.hypixel.hytale.server.core.universe.world.SoundUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.TeleportUtil;

import java.util.Collections;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SpawnCommands {

    private static final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public static class SetSpawnCommand extends AbstractPlayerCommand {
        public SetSpawnCommand() { super("setspawn", "Sets the global spawn"); requirePermission("xqediicore.spawn.setspawn"); }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            HeadRotation headRot = store.getComponent(ref, HeadRotation.getComponentType());

            if (transform != null) {
                Vector3f rotation = (headRot != null) ? headRot.getRotation() : transform.getRotation();

                DataManager.getInstance().setSpawn(new DataManager.SavedLocation(world.getName(), transform.getPosition().x, transform.getPosition().y, transform.getPosition().z, rotation.getYaw(), rotation.getPitch()));
                player.sendMessage(LanguageManager.getMsg("spawn.set", "%world%", world.getName()));
            }
        }
    }

    public static class SpawnCommand extends AbstractPlayerCommand {
        public SpawnCommand() { super("spawn", "Teleports to spawn");
            requirePermission("xqediicore.spawn.teleport");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            DataManager.SavedLocation loc = DataManager.getInstance().getSpawn();
            if (loc == null) {
                player.sendMessage(LanguageManager.getMsg("spawn.not-set"));
                return;
            }

            String targetWorldName = (loc.world != null) ? loc.world : "default";
            String currentWorldName = world.getName();
            java.util.UUID playerUUID = player.getUuid();

            TeleportUtil.teleport(store, ref, targetWorldName, loc.x, loc.y, loc.z, (float) loc.yaw, (float) loc.pitch);
            player.sendMessage(LanguageManager.getMsg("spawn.teleported"));
            SoundUtil.playSoundEvent2dToPlayer(player, SoundEvent.getAssetMap().getIndex("SFX_CREATIVE_PLAY_BRUSH_MODE"), SoundCategory.UI);

            if (!currentWorldName.equals(targetWorldName)) {

                DataManager.BlockParticle spawnParticle = DataManager.getInstance().getBlockParticle("spawn");

                if (spawnParticle != null) {
                    scheduler.schedule(() -> {
                        World targetWorld = Universe.get().getWorld(targetWorldName);

                        if (targetWorld != null) {
                            targetWorld.execute(() -> {
                                EntityStore targetStore = targetWorld.getEntityStore();
                                Ref<EntityStore> newRef = targetStore.getRefFromUUID(playerUUID);

                                if (newRef != null && newRef.isValid()) {
                                    playParticleEffect(newRef.getStore(), newRef, spawnParticle);
                                }
                            });
                        }
                    }, 1000, TimeUnit.MILLISECONDS);
                }
            }
        }

        private void playParticleEffect(Store<EntityStore> store, Ref<EntityStore> ref, DataManager.BlockParticle spawnParticle) {
            try {
                Vector3d pos = new Vector3d(
                        spawnParticle.location.x,
                        spawnParticle.location.y,
                        spawnParticle.location.z
                );

                ParticleUtil.spawnParticleEffect(
                        spawnParticle.particleName,
                        pos,
                        new Vector3f(0, 0, 0),
                        Collections.singletonList(ref),
                        store
                );
            } catch (Exception ignored) {}
        }
    }
}