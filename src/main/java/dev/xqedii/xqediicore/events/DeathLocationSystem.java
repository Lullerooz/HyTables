package dev.xqedii.xqediicore.events;

import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.component.system.RefChangeSystem;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.LanguageManager;

import javax.annotation.Nonnull;

public class DeathLocationSystem extends RefChangeSystem<EntityStore, DeathComponent> {

    @Nonnull
    @Override
    public ComponentType<EntityStore, DeathComponent> componentType() {
        return DeathComponent.getComponentType();
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.any();
    }

    @Override
    public void onComponentAdded(@Nonnull Ref<EntityStore> ref, @Nonnull DeathComponent component, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer) {
        PlayerRef playerRef = (PlayerRef) store.getComponent(ref, PlayerRef.getComponentType());
        if (playerRef == null) return;

        TransformComponent transform = (TransformComponent) store.getComponent(ref, TransformComponent.getComponentType());
        if (transform == null) return;

        EntityStore entityStore = (EntityStore) store.getExternalData();
        World world = entityStore.getWorld();
        if (world == null) return;

        Vector3d pos = transform.getPosition();
        Vector3f rot = transform.getRotation();

        DataManager.UserData user = DataManager.getInstance().getUser(playerRef.getUuid().toString());
        user.lastDeathLocation = new DataManager.SavedLocation(
                world.getName(),
                pos.x, pos.y, pos.z,
                rot.getYaw(), rot.getPitch()
        );
        DataManager.getInstance().saveUser(playerRef.getUuid().toString());

        if (DataManager.getInstance().hasPermission(playerRef.getUuid().toString(), "xqediicore.back")) {
            playerRef.sendMessage(LanguageManager.getMsg("death.msg"));
        }
    }

    @Override
    public void onComponentSet(@Nonnull Ref<EntityStore> ref, DeathComponent oldComponent, @Nonnull DeathComponent newComponent, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer) {}

    @Override
    public void onComponentRemoved(@Nonnull Ref<EntityStore> ref, @Nonnull DeathComponent component, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> buffer) {}
}