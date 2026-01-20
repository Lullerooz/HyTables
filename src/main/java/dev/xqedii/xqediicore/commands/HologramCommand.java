package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.holograms.HologramData;
import dev.xqedii.xqediicore.holograms.HologramEntityUtil;
import dev.xqedii.xqediicore.holograms.HologramManager;
import dev.xqedii.xqediicore.holograms.HologramSerializer;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.LanguageManager;

public class HologramCommand extends AbstractPlayerCommand {

    public HologramCommand() {
        super("holo", "Manage holograms");
        requirePermission("xqediicore.hologram");
        setAllowsExtraArguments(true);
    }

    @Override
    protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
        String[] args = context.getInputString().split(" ");
        if (args.length < 2) {
            sendHelp(player);
            return;
        }

        String sub = args[1].toLowerCase();

        if (sub.equals("reload")) {
            player.sendMessage(LanguageManager.getMsg("holograms.reloading"));
            int removed = HologramEntityUtil.killAllHologramEntities(world);
            HologramManager.clear();
            HologramSerializer.loadAll();
            for (HologramData data : HologramManager.getHolograms().values()) {
                HologramEntityUtil.spawnHologram(data);
            }

            player.sendMessage(LanguageManager.getMsg("holograms.reloaded", "%count%", removed, "%loaded%", HologramManager.getHolograms().size()));
            return;
        }
        if (sub.equals("create")) {
            if (args.length < 4) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/holo create <name> [#color] <text>"));
                return;
            }
            String name = args[2];
            String colorArg = args[3];

            String color = "#FFFFFF";
            int textStartArgs = 3;

            if (colorArg.startsWith("#")) {
                color = colorArg;
                textStartArgs = 4;
            }

            TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
            if (t == null) return;

            Vector3d playerPos = t.getPosition();
            Vector3d holoPos = new Vector3d(playerPos.x, playerPos.y, playerPos.z);

            HologramData data = HologramManager.createHologram(name, world.getName(), holoPos);
            if (data == null) {
                player.sendMessage(LanguageManager.getMsg("holograms.exists", "%name%", name));
                return;
            }

            data.setColor(color);

            StringBuilder text = new StringBuilder();
            for (int i = textStartArgs; i < args.length; i++) text.append(args[i]).append(" ");
            data.textLines.add(text.toString().trim());

            HologramEntityUtil.spawnHologram(data);
            HologramSerializer.saveAll();

            player.sendMessage(LanguageManager.getMsg("holograms.created", "%name%", name));
            return;
        }

        if (sub.equals("addline")) {
            if (args.length < 4) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/holo addline <name> <text>"));
                return;
            }
            String name = args[2];
            HologramData data = HologramManager.getHologram(name);
            if (data == null) {
                player.sendMessage(LanguageManager.getMsg("holograms.not-found", "%name%", name));
                return;
            }

            StringBuilder text = new StringBuilder();
            for (int i = 3; i < args.length; i++) text.append(args[i]).append(" ");
            data.textLines.add(text.toString().trim());

            HologramEntityUtil.refreshHologram(data);
            HologramSerializer.saveAll();

            player.sendMessage(LanguageManager.getMsg("holograms.line-added", "%name%", name));
            return;
        }

        if (sub.equals("setline")) {
            if (args.length < 5) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/holo setline <name> <line_number> <text>"));
                return;
            }
            String name = args[2];
            HologramData data = HologramManager.getHologram(name);
            if (data == null) {
                player.sendMessage(LanguageManager.getMsg("holograms.not-found", "%name%", name));
                return;
            }

            try {
                int lineNum = Integer.parseInt(args[3]);
                int index = lineNum - 1;

                if (index >= 0 && index < data.textLines.size()) {
                    StringBuilder text = new StringBuilder();
                    for (int i = 4; i < args.length; i++) text.append(args[i]).append(" ");

                    data.textLines.set(index, text.toString().trim());

                    HologramEntityUtil.refreshHologram(data);
                    HologramSerializer.saveAll();
                    player.sendMessage(LanguageManager.getMsg("holograms.line-updated", "%line%", lineNum, "%name%", name));
                } else {
                    player.sendMessage(LanguageManager.getMsg("holograms.invalid-line", "%total%", data.textLines.size()));
                }
            } catch (NumberFormatException e) {
                player.sendMessage(LanguageManager.getMsg("general.invalid-number"));
            }
            return;
        }

        if (sub.equals("removeline")) {
            if (args.length < 4) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/holo removeline <name> <line_number>"));
                return;
            }
            String name = args[2];
            HologramData data = HologramManager.getHologram(name);
            if (data == null) {
                player.sendMessage(LanguageManager.getMsg("holograms.not-found", "%name%", name));
                return;
            }

            try {
                int lineNum = Integer.parseInt(args[3]);
                int index = lineNum - 1;

                if (index >= 0 && index < data.textLines.size()) {
                    data.textLines.remove(index);
                    HologramEntityUtil.refreshHologram(data);
                    HologramSerializer.saveAll();
                    player.sendMessage(LanguageManager.getMsg("holograms.line-removed", "%line%", lineNum, "%name%", name));
                } else {
                    player.sendMessage(LanguageManager.getMsg("holograms.invalid-line", "%total%", data.textLines.size()));
                }
            } catch (NumberFormatException e) {
                player.sendMessage(LanguageManager.getMsg("general.invalid-number"));
            }
            return;
        }

        if (sub.equals("delete") || sub.equals("remove")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/holo delete <name>"));
                return;
            }
            String name = args[2];
            HologramData data = HologramManager.getHologram(name);
            if (data == null) {
                player.sendMessage(LanguageManager.getMsg("holograms.not-found", "%name%", name));
                return;
            }

            HologramEntityUtil.despawnHologram(data);
            HologramManager.removeHologram(name);
            HologramSerializer.saveAll();
            player.sendMessage(LanguageManager.getMsg("holograms.deleted", "%name%", name));
            return;
        }

        if (sub.equals("move") || sub.equals("movehere")) {
            if (args.length < 3) {
                player.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/holo movehere <name>"));
                return;
            }
            String name = args[2];
            HologramData data = HologramManager.getHologram(name);
            if (data == null) {
                player.sendMessage(LanguageManager.getMsg("holograms.not-found", "%name%", name));
                return;
            }

            TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
            if (t == null) return;

            Vector3d playerPos = t.getPosition();
            data.setPosition(new Vector3d(playerPos.x, playerPos.y, playerPos.z));

            HologramEntityUtil.refreshHologram(data);
            HologramSerializer.saveAll();
            player.sendMessage(LanguageManager.getMsg("holograms.moved", "%name%", name));
            return;
        }

        if (sub.equals("list")) {
            player.sendMessage(LanguageManager.getMsg("general.empty"));
            player.sendMessage(LanguageManager.getMsg("holograms.list-header"));
            player.sendMessage(LanguageManager.getMsg("general.empty"));
            if (HologramManager.getHolograms().isEmpty()) {
                player.sendMessage(LanguageManager.getMsg("crates.none"));
            } else {
                for (String name : HologramManager.getHolograms().keySet()) {
                    player.sendMessage(LanguageManager.getMsg("general.list-bullet", "%text%", name));
                }
            }
            player.sendMessage(LanguageManager.getMsg("general.empty"));
            return;
        }

        sendHelp(player);
    }

    private void sendHelp(PlayerRef p) {
        p.sendMessage(LanguageManager.getMsg("general.empty"));
        p.sendMessage(LanguageManager.getMsg("holograms.help-header"));
        p.sendMessage(LanguageManager.getMsg("holograms.help-sub"));
        p.sendMessage(LanguageManager.getMsg("holograms.help-create"));
        p.sendMessage(LanguageManager.getMsg("holograms.help-add"));
        p.sendMessage(LanguageManager.getMsg("holograms.help-set"));
        p.sendMessage(LanguageManager.getMsg("holograms.help-rem"));
        p.sendMessage(LanguageManager.getMsg("holograms.help-move"));
        p.sendMessage(LanguageManager.getMsg("holograms.help-del"));
        p.sendMessage(LanguageManager.getMsg("holograms.help-list"));
        p.sendMessage(LanguageManager.getMsg("holograms.help-reload"));
        p.sendMessage(LanguageManager.getMsg("general.empty"));
    }
}