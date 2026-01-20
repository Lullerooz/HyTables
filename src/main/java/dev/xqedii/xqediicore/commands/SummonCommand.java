package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.npc.NPCPlugin;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.MobListManager;

import java.util.List;

public class SummonCommand extends AbstractPlayerCommand {

    private final RequiredArg<String> entityArg = this.withRequiredArg("entity", "Entity Name", ArgTypes.STRING);

    public SummonCommand() {
        super("summon", "Summons an entity.");
        requirePermission("xqediicore.summon");
        this.setAllowsExtraArguments(true);
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, World world) {
        String inputName = context.get(entityArg);
        int amount = 1;

        spawn(inputName, amount, playerRef, store, ref);
    }

    private void spawn(String inputName, int amount, PlayerRef playerRef, Store<EntityStore> store, Ref<EntityStore> ref) {
        String validName = MobListManager.getInstance().matchMobName(inputName);

        if (validName == null) {
            String suggestion = MobListManager.getInstance().findSuggestion(inputName);
            if (suggestion != null) {
                playerRef.sendMessage(LanguageManager.getMsg("summon.not-found-hint", "%name%", inputName, "%suggestion%", suggestion));
            } else {
                playerRef.sendMessage(LanguageManager.getMsg("summon.not-found", "%name%", inputName));
            }
            return;
        }

        int roleIndex = NPCPlugin.get().getIndex(validName);

        TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
        if (transform == null) {
            playerRef.sendMessage(LanguageManager.getMsg("summon.error-pos"));
            return;
        }

        Vector3d basePosition = transform.getPosition().clone();
        Vector3f rotation = transform.getRotation();

        double yawRad = Math.toRadians(-rotation.getYaw());
        basePosition.x += Math.sin(yawRad) * 3.0;
        basePosition.z += Math.cos(yawRad) * 3.0;
        basePosition.y += 1.0;

        try {
            NPCPlugin.get().spawnEntity(store, roleIndex, basePosition, rotation, null, null);
            playerRef.sendMessage(LanguageManager.getMsg("summon.success", "%name%", validName));
        } catch (Exception e) {
            e.printStackTrace();
            playerRef.sendMessage(LanguageManager.getMsg("summon.error"));
        }
    }
}