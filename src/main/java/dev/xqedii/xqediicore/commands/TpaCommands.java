package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.TeleportUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TpaCommands {

    private static final Map<UUID, TpaRequest> requests = new HashMap<>();

    enum RequestType {
        NORMAL,
        HERE
    }

    static class TpaRequest {
        UUID sender;
        long timestamp;
        RequestType type;

        TpaRequest(UUID sender, RequestType type) {
            this.sender = sender;
            this.timestamp = System.currentTimeMillis();
            this.type = type;
        }
    }

    public static class TpaCommand extends AbstractPlayerCommand {
        private final RequiredArg<String> targetArg = this.withRequiredArg("player", "Player Name", ArgTypes.STRING);
        public TpaCommand() { super("tpa", "Request teleport to player");
            requirePermission("xqediicore.tpa.use");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String targetName = context.get(targetArg);
            PlayerRef target = findTarget(targetName);

            if (target == null) {
                player.sendMessage(LanguageManager.getMsg("general.player-not-found-simple"));
                return;
            }
            if (target.getUuid().equals(player.getUuid())) {
                player.sendMessage(LanguageManager.getMsg("tpa.self"));
                return;
            }

            requests.put(target.getUuid(), new TpaRequest(player.getUuid(), RequestType.NORMAL));

            player.sendMessage(LanguageManager.getMsg("tpa.sent", "%target%", target.getUsername()));
            target.sendMessage(LanguageManager.getMsg("tpa.received", "%sender%", player.getUsername()));
            target.sendMessage(LanguageManager.getMsg("tpa.hint", "%sender%", player.getUsername()));
            target.sendMessage(LanguageManager.getMsg("tpa.expires"));
        }
    }

    public static class TpaHereCommand extends AbstractPlayerCommand {
        private final RequiredArg<String> targetArg = this.withRequiredArg("player", "Player Name", ArgTypes.STRING);
        public TpaHereCommand() { super("tpahere", "Request player to teleport to you");
            requirePermission("xqediicore.tpahere.use");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String targetName = context.get(targetArg);
            PlayerRef target = findTarget(targetName);

            if (target == null) {
                player.sendMessage(LanguageManager.getMsg("general.player-not-found-simple"));
                return;
            }
            if (target.getUuid().equals(player.getUuid())) {
                player.sendMessage(LanguageManager.getMsg("tpa.self"));
                return;
            }

            requests.put(target.getUuid(), new TpaRequest(player.getUuid(), RequestType.HERE));

            player.sendMessage(LanguageManager.getMsg("tpahere.sent", "%target%", target.getUsername()));
            target.sendMessage(LanguageManager.getMsg("tpahere.received", "%sender%", player.getUsername()));
            target.sendMessage(LanguageManager.getMsg("tpa.hint", "%sender%", player.getUsername()));
            target.sendMessage(LanguageManager.getMsg("tpa.expires"));
        }
    }

    public static class TpAcceptCommand extends AbstractPlayerCommand {
        public TpAcceptCommand() { super("tpaccept", "Accept teleport request");
            requirePermission("xqediicore.tpa.accept");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            TpaRequest req = requests.get(player.getUuid());

            if (req == null || (System.currentTimeMillis() - req.timestamp) > 60000) {
                player.sendMessage(LanguageManager.getMsg("tpa.expired"));
                requests.remove(player.getUuid());
                return;
            }

            PlayerRef senderRef = null;
            for(PlayerRef p : Universe.get().getPlayers()) {
                if(p.getUuid().equals(req.sender)) {
                    senderRef = p;
                    break;
                }
            }

            if (senderRef == null) {
                player.sendMessage(LanguageManager.getMsg("tpa.offline"));
                requests.remove(player.getUuid());
                return;
            }

            if (req.type == RequestType.NORMAL) {
                performTeleport(senderRef, player, player.getUsername());
                player.sendMessage(LanguageManager.getMsg("tpa.accepted"));
            } else {
                performTeleport(player, senderRef, senderRef.getUsername());
                player.sendMessage(LanguageManager.getMsg("tpahere.accepted"));
            }

            requests.remove(player.getUuid());
        }

        private void performTeleport(PlayerRef whoToTeleport, PlayerRef destinationTarget, String destName) {
            if (destinationTarget.getReference() == null || !destinationTarget.isValid()) return;

            Store<EntityStore> destStore = destinationTarget.getReference().getStore();
            TransformComponent destTransform = destStore.getComponent(destinationTarget.getReference(), TransformComponent.getComponentType());

            String destWorldName = destStore.getExternalData().getWorld().getName();

            if (destTransform != null) {
                Vector3d pos = destTransform.getPosition();

                TeleportUtil.teleport(
                        whoToTeleport.getReference().getStore(),
                        whoToTeleport.getReference(),
                        destWorldName,
                        pos.x, pos.y, pos.z, 0, 0
                );

                whoToTeleport.sendMessage(LanguageManager.getMsg("tpa.teleporting"));
            }
        }
    }

    public static class TpDenyCommand extends AbstractPlayerCommand {
        public TpDenyCommand() { super("tpadeny", "Deny teleport request");
            requirePermission("xqediicore.tpa.deny");
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            if (requests.remove(player.getUuid()) != null) {
                player.sendMessage(LanguageManager.getMsg("tpa.denied"));
            } else {
                player.sendMessage(LanguageManager.getMsg("tpa.none"));
            }
        }
    }

    private static PlayerRef findTarget(String name) {
        for(PlayerRef p : Universe.get().getPlayers()) {
            if(p.getUsername().equalsIgnoreCase(name)) {
                return p;
            }
        }
        return null;
    }
}