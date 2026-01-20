package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.*;
import com.hypixel.hytale.server.core.modules.physics.component.Velocity;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.npc.entities.NPCEntity;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.entity.Frozen;
import com.hypixel.hytale.server.core.modules.interaction.Interactions;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.protocol.MovementStates;
import it.unimi.dsi.fastutil.Pair;

import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class NPCManager {
    private static final NPCManager INSTANCE = new NPCManager();
    public static NPCManager getInstance() { return INSTANCE; }

    private final Map<UUID, String> entityToNpcName = new ConcurrentHashMap<>();
    private final Map<String, Ref<EntityStore>> npcNameToRef = new ConcurrentHashMap<>();

    private final String[] FALLBACK_ROLES = {"scara_male", "scara_female", "kweebec", "pigeon"};

    public void spawnAll() {
        npcNameToRef.clear();
        entityToNpcName.clear();

        for (DataManager.NPCData data : DataManager.getInstance().getAllNPCs()) {
            removeEntityAtLocation(data);
            spawnNPC(data);
        }
    }

    public void maintainNPCs() {
        for (DataManager.NPCData data : DataManager.getInstance().getAllNPCs()) {
            String nameKey = data.name.toLowerCase();
            Ref<EntityStore> ref = npcNameToRef.get(nameKey);

            World world = Universe.get().getWorld(data.location.world);
            if (world == null) continue;

            if (ref != null && ref.isValid()) {
                world.execute(() -> {
                    if (ref.isValid()) {
                        applyComponents(ref, data);
                    }
                });
                continue;
            }

            world.execute(() -> {
                Store<EntityStore> store = world.getEntityStore().getStore();
                Vector3d targetPos = new Vector3d(data.location.x, data.location.y, data.location.z);

                Queue<Ref<EntityStore>> foundEntities = new ConcurrentLinkedQueue<>();

                store.forEachEntityParallel(TransformComponent.getComponentType(), (index, chunk, buffer) -> {
                    Ref<EntityStore> foundRef = chunk.getReferenceTo(index);
                    if (buffer.getComponent(foundRef, Player.getComponentType()) != null) return;

                    TransformComponent transform = buffer.getComponent(foundRef, TransformComponent.getComponentType());

                    if (transform != null && transform.getPosition().distanceTo(targetPos) < 0.5) {
                        foundEntities.add(foundRef);
                    }
                });

                for (Ref<EntityStore> foundRef : foundEntities) {
                    if (foundRef.isValid()) {
                        UUIDComponent uuidComp = store.getComponent(foundRef, UUIDComponent.getComponentType());
                        if (uuidComp != null) {
                            entityToNpcName.put(uuidComp.getUuid(), nameKey);
                            npcNameToRef.put(nameKey, foundRef);
                            applyComponents(foundRef, data);
                        }
                    }
                }
            });
        }
    }

    public void removeEntityAtLocation(DataManager.NPCData data) {
        World world = Universe.get().getWorld(data.location.world);
        if (world == null) return;

        world.execute(() -> {
            Store<EntityStore> store = world.getEntityStore().getStore();
            Vector3d targetPos = new Vector3d(data.location.x, data.location.y, data.location.z);

            Queue<Ref<EntityStore>> toRemove = new ConcurrentLinkedQueue<>();

            store.forEachEntityParallel(TransformComponent.getComponentType(), (index, chunk, buffer) -> {
                Ref<EntityStore> ref = chunk.getReferenceTo(index);
                if (buffer.getComponent(ref, Player.getComponentType()) != null) return;

                TransformComponent transform = buffer.getComponent(ref, TransformComponent.getComponentType());

                if (transform != null) {
                    if (transform.getPosition().distanceTo(targetPos) < 0.5) {
                        toRemove.add(ref);
                    }
                }
            });

            for (Ref<EntityStore> ref : toRemove) {
                if (ref.isValid()) {
                    store.removeEntity(ref, com.hypixel.hytale.component.RemoveReason.REMOVE);
                }
            }
        });
    }

    public void removeNPC(String name) {
        String key = name.toLowerCase();
        Ref<EntityStore> ref = npcNameToRef.remove(key);

        if (ref != null && ref.isValid()) {
            Store<EntityStore> store = ref.getStore();

            if (store.getComponent(ref, Player.getComponentType()) != null) return;

            UUIDComponent uuidComp = store.getComponent(ref, UUIDComponent.getComponentType());
            if (uuidComp != null) entityToNpcName.remove(uuidComp.getUuid());

            store.removeEntity(ref, com.hypixel.hytale.component.RemoveReason.REMOVE);
        } else {
            DataManager.NPCData data = DataManager.getInstance().getNPC(name);
            if (data != null) {
                removeEntityAtLocation(data);
            }
        }
    }

    public void spawnNPC(DataManager.NPCData data) {
        npcNameToRef.remove(data.name.toLowerCase());

        World world = Universe.get().getWorld(data.location.world);
        if (world == null) return;

        world.execute(() -> {
            try {
                Store<EntityStore> store = world.getEntityStore().getStore();

                String targetRole = (data.skin != null && !data.skin.isEmpty()) ? data.skin : "scara_male";
                if (targetRole.equalsIgnoreCase("player")) {
                    targetRole = "scara_male";
                }

                int roleIndex = NPCPlugin.get().getIndex(targetRole);
                if (roleIndex < 0) {
                    for (String fb : FALLBACK_ROLES) {
                        int idx = NPCPlugin.get().getIndex(fb);
                        if (idx >= 0) { targetRole = fb; roleIndex = idx; break; }
                    }
                }

                Vector3d pos = new Vector3d(data.location.x, data.location.y, data.location.z);
                Vector3f rot = new Vector3f((float) data.location.pitch, (float) data.location.yaw, 0);

                Pair<Ref<EntityStore>, NPCEntity> pair = NPCPlugin.get().spawnEntity(store, roleIndex, pos, rot, null, null);

                if (pair != null && pair.first() != null && pair.first().isValid()) {
                    Ref<EntityStore> ref = pair.first();

                    UUIDComponent uuidComp = store.getComponent(ref, UUIDComponent.getComponentType());
                    if (uuidComp != null) {
                        entityToNpcName.put(uuidComp.getUuid(), data.name.toLowerCase());
                    }
                    npcNameToRef.put(data.name.toLowerCase(), ref);

                    applyComponents(ref, data);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void applyComponents(Ref<EntityStore> ref, DataManager.NPCData data) {
        Store<EntityStore> store = ref.getStore();

        if (store.getComponent(ref, Frozen.getComponentType()) == null)
            store.putComponent(ref, Frozen.getComponentType(), Frozen.get());

        if (store.getComponent(ref, Invulnerable.getComponentType()) == null)
            store.putComponent(ref, Invulnerable.getComponentType(), Invulnerable.INSTANCE);

        if (store.getComponent(ref, Interactable.getComponentType()) == null)
            store.putComponent(ref, Interactable.getComponentType(), Interactable.INSTANCE);



        Interactions interactions = store.getComponent(ref, Interactions.getComponentType());
        if (interactions == null) {
            interactions = new Interactions();
            store.putComponent(ref, Interactions.getComponentType(), interactions);
        }
        interactions.setInteractionId(InteractionType.Use, "XqediiNPC");

        store.putComponent(ref, DisplayNameComponent.getComponentType(), new DisplayNameComponent(ColorUtil.colorize(data.name)));

        if (store.getComponent(ref, Velocity.getComponentType()) != null) {
            store.removeComponent(ref, Velocity.getComponentType());
        }

        if (store.getComponent(ref, ActiveAnimationComponent.getComponentType()) != null) {
            store.removeComponent(ref, ActiveAnimationComponent.getComponentType());
        }

        MovementStatesComponent moveComp = (MovementStatesComponent) store.getComponent(ref, MovementStatesComponent.getComponentType());
        if (moveComp == null) {
            moveComp = new MovementStatesComponent();
        }

        MovementStates states = moveComp.getMovementStates();
        states.walking = false;
        states.running = false;
        states.sprinting = false;
        states.crouching = false;
        states.jumping = false;
        states.falling = false;

        states.idle = true;
        states.horizontalIdle = true;
        states.onGround = true;

        store.putComponent(ref, MovementStatesComponent.getComponentType(), moveComp);

        if (store.getComponent(ref, MovementAudioComponent.getComponentType()) != null) {
            store.removeComponent(ref, MovementAudioComponent.getComponentType());
        }

        if (store.getComponent(ref, AudioComponent.getComponentType()) != null) {
            store.removeComponent(ref, AudioComponent.getComponentType());
        }

        if (data.location != null) {
            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            if (transform != null) {
                Vector3d currentPos = transform.getPosition();
                Vector3f configRot = new Vector3f((float) data.location.pitch, (float) data.location.yaw, 0);

                if (transform.getRotation().distanceTo(configRot) > 0.1) {
                    store.putComponent(ref, TransformComponent.getComponentType(), new TransformComponent(currentPos, configRot));
                }
            }
        }
    }

    public String getNpcNameFromEntity(UUID uuid) {
        return entityToNpcName.get(uuid);
    }

    public void registerFixedUUID(UUID uuid, String name) {
        entityToNpcName.put(uuid, name.toLowerCase());
    }
}