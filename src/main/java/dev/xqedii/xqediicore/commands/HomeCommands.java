package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3f;
import com.hypixel.hytale.server.core.command.system.CommandContext;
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

public class HomeCommands {

    public static class SetHomeCommand extends AbstractPlayerCommand {
        public SetHomeCommand() {
            super("sethome", "Sets a home location");
            requirePermission("xqediicore.sethome.use");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            HeadRotation headRot = store.getComponent(ref, HeadRotation.getComponentType());

            if (transform == null) {
                player.sendMessage(LanguageManager.getMsg("home.error-loc"));
                return;
            }

            String uuid = player.getUuid().toString();
            DataManager.UserData user = DataManager.getInstance().getUser(uuid);
            String[] args = context.getInputString().split("\\s+");

            String homeName = (args.length > 1) ? args[1].toLowerCase() : "home";

            if (!user.homes.containsKey(homeName)) {
                int maxHomes = getMaxHomes(uuid);
                if (user.homes.size() >= maxHomes) {
                    player.sendMessage(LanguageManager.getMsg("home.limit", "%current%", user.homes.size(), "%max%", maxHomes));
                    player.sendMessage(LanguageManager.getMsg("home.limit-hint"));
                    return;
                }
            }

            Vector3f rotation = (headRot != null) ? headRot.getRotation() : transform.getRotation();

            DataManager.getInstance().setHome(uuid, homeName, new DataManager.SavedLocation(
                    world.getName(),
                    transform.getPosition().x, transform.getPosition().y, transform.getPosition().z,
                    rotation.getYaw(), rotation.getPitch()
            ));
            player.sendMessage(LanguageManager.getMsg("home.set", "%home%", homeName));
        }

        private int getMaxHomes(String uuid) {
            if (DataManager.getInstance().hasPermission(uuid, "xqediicore.homes.*")) return 100;
            for (int i = 50; i >= 1; i--) {
                if (DataManager.getInstance().hasPermission(uuid, "xqediicore.homes." + i)) {
                    return i;
                }
            }
            return 1;
        }
    }

    public static class HomeCommand extends AbstractPlayerCommand {
        public HomeCommand() {
            super("home", "Teleport to a home");
            requirePermission("xqediicore.sethome.teleport");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");

            if (args.length <= 1) {
                com.hypixel.hytale.server.core.entity.entities.Player playerComp =
                        store.getComponent(ref, com.hypixel.hytale.server.core.entity.entities.Player.getComponentType());

                if (playerComp != null) {
                    playerComp.getPageManager().openCustomPage(ref, store, new dev.xqedii.xqediicore.gui.HomeGUI(player));
                }
                return;
            }

            String uuid = player.getUuid().toString();
            DataManager.UserData user = DataManager.getInstance().getUser(uuid);

            String homeName = args[1].toLowerCase();
            DataManager.SavedLocation loc = user.homes.get(homeName);

            if (loc == null) {
                player.sendMessage(LanguageManager.getMsg("home.not-exist", "%home%", homeName));
                return;
            }

            TeleportUtil.teleport(store, ref, loc.world, loc.x, loc.y, loc.z, (float) loc.yaw, (float) loc.pitch);

            player.sendMessage(LanguageManager.getMsg("home.teleported", "%home%", homeName));
        }
    }

    public static class HomesCommand extends AbstractPlayerCommand {
        public HomesCommand() {
            super("homes", "List your homes");
            requirePermission("xqediicore.sethome.list");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String uuid = player.getUuid().toString();
            DataManager.UserData user = DataManager.getInstance().getUser(uuid);

            if (user.homes.isEmpty()) {
                player.sendMessage(LanguageManager.getMsg("home.none"));
            } else {
                String homesList = String.join("&f, &f", user.homes.keySet());
                player.sendMessage(LanguageManager.getMsg("home.list"));
                player.sendMessage(LanguageManager.getMsg("home.list-format", "%homes%", homesList));
            }
            player.sendMessage(ColorUtil.colorize(""));
        }
    }

    public static class DelHomeCommand extends AbstractPlayerCommand {
        public DelHomeCommand(String name) {
            super(name, "Deletes a home");
            requirePermission("xqediicore.delhome");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");

            if (args.length <= 1) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/delhome <name>"));
                return;
            }

            String homeName = args[1].toLowerCase();
            String uuid = player.getUuid().toString();
            DataManager.UserData user = DataManager.getInstance().getUser(uuid);

            if (!user.homes.containsKey(homeName)) {
                player.sendMessage(LanguageManager.getMsg("home.not-exist", "%home%", homeName));
                return;
            }

            user.homes.remove(homeName);
            DataManager.getInstance().saveUser(uuid);
            player.sendMessage(LanguageManager.getMsg("home.deleted", "%home%", homeName));
        }
    }
}