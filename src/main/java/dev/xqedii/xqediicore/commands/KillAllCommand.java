package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.entities.NPCEntity;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.MobListManager;
import dev.xqedii.xqediicore.utils.NPCManager;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public class KillAllCommand extends AbstractPlayerCommand {

    private final RequiredArg<String> targetArg = this.withRequiredArg("target", "Target (all, drops, npc, mob name, player)", ArgTypes.STRING);

    public KillAllCommand(String cmdName) {
        super(cmdName, "Kills specified entities or players.");
        this.requirePermission("xqediicore.kill");
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, World world) {

        String target = context.get(targetArg);
        List<Ref<EntityStore>> allRefs = getAllEntitiesDirectly(store);
        List<Ref<EntityStore>> toKill = new ArrayList<>();
        int count = 0;

        if (target.equalsIgnoreCase("all")) {
            for (Ref<EntityStore> entityRef : allRefs) {
                if (entityRef == null || !entityRef.isValid()) continue;
                try {
                    if (store.getComponent(entityRef, Player.getComponentType()) != null) continue;

                    UUIDComponent uuidComp = store.getComponent(entityRef, UUIDComponent.getComponentType());
                    if (uuidComp != null) {
                        if (NPCManager.getInstance().getNpcNameFromEntity(uuidComp.getUuid()) != null) {
                            continue;
                        }
                    }

                    toKill.add(entityRef);
                } catch (Exception ignored) {}
            }
            count = processKilling(store, toKill);
            playerRef.sendMessage(LanguageManager.getMsg("killall.removed", "%count%", count));
            return;
        }

        if (target.equalsIgnoreCase("drops") || target.equalsIgnoreCase("items")) {
            for (Ref<EntityStore> entityRef : allRefs) {
                if (entityRef == null || !entityRef.isValid()) continue;
                try {
                    if (store.getComponent(entityRef, Player.getComponentType()) != null) continue;

                    if (store.getComponent(entityRef, EntityStatMap.getComponentType()) != null) continue;

                    toKill.add(entityRef);
                } catch (Exception ignored) {}
            }
            count = processKilling(store, toKill);
            playerRef.sendMessage(LanguageManager.getMsg("killall.removed-drops", "%count%", count));
            return;
        }

        if (target.equalsIgnoreCase("npc") || target.equalsIgnoreCase("npcs")) {
            for (Ref<EntityStore> entityRef : allRefs) {
                if (entityRef == null || !entityRef.isValid()) continue;
                try {
                    UUIDComponent uuidComp = store.getComponent(entityRef, UUIDComponent.getComponentType());
                    if (uuidComp != null) {
                        if (NPCManager.getInstance().getNpcNameFromEntity(uuidComp.getUuid()) != null) {
                            toKill.add(entityRef);
                        }
                    }
                } catch (Exception ignored) {}
            }
            count = processKilling(store, toKill);
            playerRef.sendMessage(LanguageManager.getMsg("killall.removed-npcs", "%count%", count));
            return;
        }

        for (PlayerRef p : world.getPlayerRefs()) {
            if (p.getUsername().equalsIgnoreCase(target)) {
                killEntity(store, p.getReference());
                playerRef.sendMessage(LanguageManager.getMsg("killall.killed-player", "%player%", p.getUsername()));
                return;
            }
        }

        String mobName = MobListManager.getInstance().matchMobName(target);
        if (mobName != null) {
            final String finalMobName = mobName;
            for (Ref<EntityStore> entityRef : allRefs) {
                if (entityRef == null || !entityRef.isValid()) continue;
                try {
                    UUIDComponent uuidComp = store.getComponent(entityRef, UUIDComponent.getComponentType());
                    if (uuidComp != null && NPCManager.getInstance().getNpcNameFromEntity(uuidComp.getUuid()) != null) {
                        continue;
                    }

                    NPCEntity npc = store.getComponent(entityRef, NPCEntity.getComponentType());
                    if (npc != null && npc.getRoleName().equalsIgnoreCase(finalMobName)) {
                        toKill.add(entityRef);
                    }
                } catch (Exception ignored) {}
            }
            count = processKilling(store, toKill);
            playerRef.sendMessage(LanguageManager.getMsg("killall.killed-mobs", "%count%", count, "%mob%", mobName));
        } else {
            playerRef.sendMessage(LanguageManager.getMsg("killall.not-found", "%target%", target));
        }
    }

    private int processKilling(Store<EntityStore> store, List<Ref<EntityStore>> list) {
        int c = 0;
        for (Ref<EntityStore> r : list) {
            if (killEntity(store, r)) c++;
        }
        return c;
    }

    @SuppressWarnings("unchecked")
    private List<Ref<EntityStore>> getAllEntitiesDirectly(Store<EntityStore> store) {
        List<Ref<EntityStore>> list = new ArrayList<>();
        try {
            Field refsField = store.getClass().getDeclaredField("refs");
            refsField.setAccessible(true);
            Object[] refsArray = (Object[]) refsField.get(store);
            if (refsArray != null) {
                for (Object o : refsArray) {
                    if (o instanceof Ref) list.add((Ref<EntityStore>) o);
                }
            }
        } catch (Exception ignored) {}
        return list;
    }

    private boolean killEntity(Store<EntityStore> store, Ref<EntityStore> entityRef) {
        if (entityRef == null || !entityRef.isValid()) return false;
        try {
            EntityStatMap stats = store.getComponent(entityRef, EntityStatMap.getComponentType());
            if (stats != null) {
                stats.setStatValue(DefaultEntityStatTypes.getHealth(), 0.0f);
                return true;
            }
            else {
                store.removeEntity(entityRef, RemoveReason.REMOVE);
                return true;
            }
        } catch (Exception e) { return false; }
    }
}