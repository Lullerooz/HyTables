package dev.xqedii.xqediicore.listeners;

import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.event.events.player.AddPlayerToWorldEvent;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.DataManager;
import java.util.function.Consumer;

public class JoinMessageListener implements Consumer<AddPlayerToWorldEvent> {

    @Override
    public void accept(AddPlayerToWorldEvent event) {
        boolean shouldBroadcast = DataManager.getInstance().getConfigBoolean("broadcast-join-message");
        if (!shouldBroadcast) {
            event.setBroadcastJoinMessage(false);
        }

        boolean onJoin = DataManager.getInstance().getConfigBoolean("spawn.teleport-on-join");

        if (onJoin) {
            DataManager.SavedLocation spawn = DataManager.getInstance().getSpawn();

            if (spawn != null) {
                String targetWorldName = (spawn.world != null) ? spawn.world : "default";

                if (event.getWorld().getName().equals(targetWorldName)) {
                    Holder<EntityStore> holder = event.getHolder();

                    TransformComponent transform = holder.getComponent(TransformComponent.getComponentType());
                    if (transform != null) {
                        transform.setPosition(new Vector3d(spawn.x, spawn.y, spawn.z));
                        transform.setRotation(new Vector3f(0, (float) spawn.yaw, 0));
                    }

                    HeadRotation headRot = holder.getComponent(HeadRotation.getComponentType());
                    if (headRot != null) {
                        headRot.setRotation(new Vector3f((float) spawn.pitch, (float) spawn.yaw, 0));
                    }
                }
            }
        }
    }
}