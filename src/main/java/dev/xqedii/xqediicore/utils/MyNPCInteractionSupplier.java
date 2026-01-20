package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.CustomUIPage;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.OpenCustomUIInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class MyNPCInteractionSupplier implements OpenCustomUIInteraction.CustomPageSupplier {

    @Nullable
    @Override
    public CustomUIPage tryCreate(@Nonnull Ref<EntityStore> playerRefFromMethod, @Nonnull ComponentAccessor<EntityStore> componentAccessor, @Nonnull PlayerRef playerRef, @Nonnull InteractionContext interactionContext) {

        try {
            Ref<EntityStore> targetRef = interactionContext.getTargetEntity();

            if (targetRef == null || !targetRef.isValid()) {
                return null;
            }

            String npcName = null;

            UUIDComponent uuidComp = componentAccessor.getComponent(targetRef, UUIDComponent.getComponentType());

            if (uuidComp != null) {
                npcName = NPCManager.getInstance().getNpcNameFromEntity(uuidComp.getUuid());
            }

            if (npcName == null) {
                TransformComponent transform = componentAccessor.getComponent(targetRef, TransformComponent.getComponentType());

                if (transform != null) {
                    Vector3d targetPos = transform.getPosition();

                    double minDistance = Double.MAX_VALUE;
                    DataManager.NPCData bestMatch = null;

                    for (DataManager.NPCData data : DataManager.getInstance().getAllNPCs()) {
                        Vector3d savedPos = new Vector3d(data.location.x, data.location.y, data.location.z);
                        double dist = targetPos.distanceTo(savedPos);

                        if (dist < minDistance) {
                            minDistance = dist;
                            bestMatch = data;
                        }
                    }

                    if (bestMatch != null && minDistance < 0.5) {
                        npcName = bestMatch.name;

                        if (uuidComp != null) {
                            NPCManager.getInstance().registerFixedUUID(uuidComp.getUuid(), npcName);
                        }
                    }
                }
            }

            if (npcName != null) {
                DataManager.NPCData data = DataManager.getInstance().getNPC(npcName);
                if (data == null) {
                    for(DataManager.NPCData d : DataManager.getInstance().getAllNPCs()) {
                        if(d.name.equalsIgnoreCase(npcName)) { data = d; break; }
                    }
                }

                if (data != null && data.command != null && !data.command.isEmpty()) {
                    Ref<EntityStore> playerEntityRef = playerRef.getReference();
                    if (playerEntityRef != null && playerEntityRef.isValid()) {
                        Player player = componentAccessor.getComponent(playerEntityRef, Player.getComponentType());
                        if (player != null) {
                            String cmd = data.command.startsWith("/") ? data.command.substring(1) : data.command;
                            CommandManager.get().handleCommand(player, cmd);
                        }
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }
}