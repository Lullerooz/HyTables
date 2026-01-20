package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.gui.BlockParticleGUI;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;
import dev.xqedii.xqediicore.utils.TeleportUtil;

public class BlockParticleCommand extends AbstractPlayerCommand {

    public BlockParticleCommand(String name) {
        super(name, "Manage block particles");
        requirePermission("xqediicore.bp");
        setAllowsExtraArguments(true);
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
        String[] args = context.getInputString().split("\\s+");

        if (args.length < 2) {
            sendHelp(player);
            return;
        }

        String sub = args[1].toLowerCase();

        if (sub.equals("list")) {
            Player playerComp = store.getComponent(ref, Player.getComponentType());
            if (playerComp != null) {
                playerComp.getPageManager().openCustomPage(ref, store, new BlockParticleGUI(player));
            }
            return;
        }

        if (sub.equals("add")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/" + args[0] + " add <id>"));
                return;
            }
            String id = args[2];
            if (DataManager.getInstance().getBlockParticle(id) != null) {
                player.sendMessage(LanguageManager.getMsg("particles.exists", "%id%", id));
                return;
            }

            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            if (transform == null) {
                player.sendMessage(LanguageManager.getMsg("particles.error-pos"));
                return;
            }

            Vector3d pos = transform.getPosition();

            double x = Math.floor(pos.x) + 0.5;
            double y = Math.floor(pos.y) + 0.5;
            double z = Math.floor(pos.z) + 0.5;

            String worldName = world.getName();

            DataManager.SavedLocation loc = new DataManager.SavedLocation(worldName, x, y, z, 0, 0);

            DataManager.getInstance().createBlockParticle(id, loc);
            player.sendMessage(LanguageManager.getMsg("particles.created", "%id%", id, "%world%", worldName));
            player.sendMessage(LanguageManager.getMsg("particles.created-hint", "%id%", id));
            return;
        }

        if (sub.equals("remove")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/" + args[0] + " remove <id>"));
                return;
            }
            String id = args[2];
            if (DataManager.getInstance().getBlockParticle(id) == null) {
                player.sendMessage(LanguageManager.getMsg("particles.not-found", "%id%", id));
                return;
            }
            DataManager.getInstance().removeBlockParticle(id);
            player.sendMessage(LanguageManager.getMsg("particles.removed", "%id%", id));
            return;
        }

        if (sub.equals("time")) {
            if (args.length < 4) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/" + args[0] + " time <id> <seconds>"));
                return;
            }
            String id = args[2];
            DataManager.BlockParticle bp = DataManager.getInstance().getBlockParticle(id);
            if (bp == null) {
                player.sendMessage(LanguageManager.getMsg("particles.not-found", "%id%", id));
                return;
            }
            try {
                double time = Double.parseDouble(args[3]);
                bp.interval = time;
                DataManager.getInstance().saveBlockParticles();
                player.sendMessage(LanguageManager.getMsg("particles.updated-interval", "%id%", id, "%time%", time));
            } catch (NumberFormatException e) {
                player.sendMessage(LanguageManager.getMsg("general.invalid-number"));
            }
            return;
        }

        if (sub.equals("type")) {
            if (args.length < 4) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/" + args[0] + " type <id> <particleName>"));
                return;
            }
            String id = args[2];
            String type = args[3];

            DataManager.BlockParticle bp = DataManager.getInstance().getBlockParticle(id);
            if (bp == null) {
                player.sendMessage(LanguageManager.getMsg("particles.not-found", "%id%", id));
                return;
            }

            bp.particleName = type;
            DataManager.getInstance().saveBlockParticles();

            dev.xqedii.xqediicore.utils.BlockParticleSystem.spawn(bp);

            player.sendMessage(LanguageManager.getMsg("particles.updated-type", "%id%", id, "%type%", type));
            return;
        }

        if (sub.equals("teleport") || sub.equals("tp")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/" + args[0] + " tp <id>"));
                return;
            }
            String id = args[2];
            DataManager.BlockParticle bp = DataManager.getInstance().getBlockParticle(id);
            if (bp == null) {
                player.sendMessage(LanguageManager.getMsg("particles.not-found", "%id%", id));
                return;
            }
            TeleportUtil.teleport(store, ref, null, bp.location);
            player.sendMessage(LanguageManager.getMsg("particles.teleported", "%id%", id));
            return;
        }

        sendHelp(player);
    }

    private void sendHelp(PlayerRef player) {
        player.sendMessage(LanguageManager.getMsg("general.empty"));
        player.sendMessage(LanguageManager.getMsg("particles.help-header"));
        player.sendMessage(LanguageManager.getMsg("particles.help-sub"));
        player.sendMessage(LanguageManager.getMsg("particles.help-list"));
        player.sendMessage(LanguageManager.getMsg("particles.help-add"));
        player.sendMessage(LanguageManager.getMsg("particles.help-type"));
        player.sendMessage(LanguageManager.getMsg("particles.help-time"));
        player.sendMessage(LanguageManager.getMsg("particles.help-remove"));
        player.sendMessage(LanguageManager.getMsg("general.empty"));
    }
}