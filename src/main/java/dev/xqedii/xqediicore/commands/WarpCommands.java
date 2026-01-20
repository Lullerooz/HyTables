package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.HeadRotation;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.TeleportUtil;
import com.hypixel.hytale.math.vector.Vector3f;

public class WarpCommands {

    public static class SetWarpCommand extends AbstractPlayerCommand {
        private final RequiredArg<String> nameArg = this.withRequiredArg("name", "Warp Name", ArgTypes.STRING);
        public SetWarpCommand() { super("setwarp", "Sets a warp"); requirePermission("xqediicore.setwarp"); }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String name = context.get(nameArg);
            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            HeadRotation headRot = store.getComponent(ref, HeadRotation.getComponentType());

            if (transform != null) {
                Vector3f rotation = (headRot != null) ? headRot.getRotation() : transform.getRotation();

                DataManager.getInstance().setWarp(name, new DataManager.SavedLocation(
                        world.getName(),
                        transform.getPosition().x, transform.getPosition().y, transform.getPosition().z,
                        rotation.getYaw(), rotation.getPitch()
                ));
                player.sendMessage(LanguageManager.getMsg("warp.set", "%name%", name));
            }
        }
    }
    public static class DelWarpCommand extends AbstractPlayerCommand {
        public DelWarpCommand() {
            super("delwarp", "Deletes a warp");
            requirePermission("xqediicore.delwarp");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");

            if (args.length < 2) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/delwarp <name>"));
                return;
            }

            String name = args[1];

            if (DataManager.getInstance().getWarp(name) == null) {
                player.sendMessage(LanguageManager.getMsg("warp.not-found", "%name%", name));
                return;
            }

            DataManager.getInstance().deleteWarp(name);
            player.sendMessage(LanguageManager.getMsg("warp.deleted", "%name%", name));
        }
    }

    public static class WarpCommand extends AbstractPlayerCommand {

        public WarpCommand() {
            super("warp", "Teleports to a warp");
            requirePermission("xqediicore.warp");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");

            if (args.length <= 1) {
                com.hypixel.hytale.server.core.entity.entities.Player playerEntity =
                        (com.hypixel.hytale.server.core.entity.entities.Player) store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());

                if (playerEntity != null) {
                    playerEntity.getPageManager().openCustomPage(ref, store, new dev.xqedii.xqediicore.gui.WarpGUI(player));
                }
                return;
            }

            String name = args[1];
            DataManager.SavedLocation loc = DataManager.getInstance().getWarp(name);

            if (loc == null) {
                player.sendMessage(LanguageManager.getMsg("warp.not-found", "%name%", name));
                return;
            }

            dev.xqedii.xqediicore.utils.TeleportUtil.teleport(store, ref, loc.world, loc.x, loc.y, loc.z, (float) loc.yaw, (float) loc.pitch);
            player.sendMessage(LanguageManager.getMsg("warp.teleported", "%name%", name));
        }
    }
}