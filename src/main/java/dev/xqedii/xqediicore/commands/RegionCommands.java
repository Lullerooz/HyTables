package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Vector3d;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import java.util.Collection;

public class RegionCommands {

    private static void sendHeader(PlayerRef player) {
        player.sendMessage(LanguageManager.getMsg("general.empty"));
        player.sendMessage(LanguageManager.getMsg("region.header"));
        player.sendMessage(LanguageManager.getMsg("region.sub"));
        player.sendMessage(LanguageManager.getMsg("general.empty"));
    }

    public static class RgCommand extends AbstractPlayerCommand {
        public RgCommand() {
            super("rg", "Region management");
            requirePermission("xqediicore.region");
            setAllowsExtraArguments(true);

            this.addSubCommand(new Pos1Command());
            this.addSubCommand(new Pos2Command());
            this.addSubCommand(new PosClearCommand());
            this.addSubCommand(new CreateCommand());
            this.addSubCommand(new DeleteCommand());
            this.addSubCommand(new ListCommand());
            this.addSubCommand(new ExpandCommand());
            this.addSubCommand(new FlagCommand());
            this.addSubCommand(new TintCommand());
            this.addSubCommand(new PriorityCommand());
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            sendHeader(player);
            player.sendMessage(LanguageManager.getMsg("region.help-list"));
            player.sendMessage(LanguageManager.getMsg("general.empty"));
        }
    }

    public static class PriorityCommand extends AbstractPlayerCommand {
        public PriorityCommand() {
            super("priority", "Set region priority (higher overrides lower)");
            requirePermission("xqediicore.regionpriority");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef p, World w) {
            String[] args = ctx.getInputString().split(" ");

            if (args.length < 4) {
                p.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rg priority <region> <value>"));
                return;
            }

            String rgName = args[2];
            DataManager.Region region = DataManager.getInstance().getRegion(rgName);

            if (region == null) {
                p.sendMessage(LanguageManager.getMsg("region.not-found"));
                return;
            }

            try {
                int priority = Integer.parseInt(args[3]);
                region.priority = priority;
                DataManager.getInstance().saveRegions();

                p.sendMessage(LanguageManager.getMsg("region.priority-set", "%region%", rgName, "%value%", priority));

            } catch (NumberFormatException e) {
                p.sendMessage(LanguageManager.getMsg("general.invalid-number"));
            }
        }
    }

    public static class TintCommand extends AbstractPlayerCommand {
        public TintCommand() {
            super("tint", "Set chunk tint color in selection");
            requirePermission("xqediicore.regiontint");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef p, World w) {
            String[] args = ctx.getInputString().split(" ");

            if (args.length < 3) {
                p.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rg tint <#hexColor>"));
                return;
            }

            String hexColor = args[2];
            DataManager.UserData user = DataManager.getInstance().getUser(p.getUuid().toString());

            if (user.pos1 == null || user.pos2 == null) {
                p.sendMessage(LanguageManager.getMsg("region.no-select"));
                return;
            }

            int color;
            try {
                if (hexColor.startsWith("#")) {
                    hexColor = hexColor.substring(1);
                }
                color = Integer.parseInt(hexColor, 16);
            } catch (NumberFormatException e) {
                p.sendMessage(LanguageManager.getMsg("region.tint-error", "%error%", "Invalid hex color"));
                return;
            }

            int minX = (int) Math.min(user.pos1.x, user.pos2.x);
            int maxX = (int) Math.max(user.pos1.x, user.pos2.x);
            int minZ = (int) Math.min(user.pos1.z, user.pos2.z);
            int maxZ = (int) Math.max(user.pos1.z, user.pos2.z);

            p.sendMessage(LanguageManager.getMsg("region.tint-set", "%hex%", hexColor));

            try {
                int chunkSize = 32;
                int minChunkX = minX >> 5;
                int maxChunkX = maxX >> 5;
                int minChunkZ = minZ >> 5;
                int maxChunkZ = maxZ >> 5;

                int chunksUpdated = 0;
                java.util.Set<Long> chunksToUpdate = new java.util.HashSet<>();

                for (int cx = minChunkX; cx <= maxChunkX; cx++) {
                    for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {

                        long chunkIndex = com.hypixel.hytale.math.util.ChunkUtil.indexChunk(cx, cz);
                        com.hypixel.hytale.component.Ref<com.hypixel.hytale.server.core.universe.world.storage.ChunkStore> ref = w.getChunkStore().getChunkReference(chunkIndex);

                        if (ref != null) {
                            com.hypixel.hytale.server.core.universe.world.chunk.BlockChunk blockChunk =
                                    (com.hypixel.hytale.server.core.universe.world.chunk.BlockChunk)
                                            w.getChunkStore().getStore().getComponent(ref, com.hypixel.hytale.server.core.universe.world.chunk.BlockChunk.getComponentType());

                            if (blockChunk != null) {
                                boolean changed = false;
                                int chunkStartX = cx * chunkSize;
                                int chunkStartZ = cz * chunkSize;

                                int startLoopX = Math.max(minX, chunkStartX);
                                int endLoopX = Math.min(maxX, chunkStartX + chunkSize - 1);
                                int startLoopZ = Math.max(minZ, chunkStartZ);
                                int endLoopZ = Math.min(maxZ, chunkStartZ + chunkSize - 1);

                                for (int worldX = startLoopX; worldX <= endLoopX; worldX++) {
                                    for (int worldZ = startLoopZ; worldZ <= endLoopZ; worldZ++) {
                                        int localX = worldX & 31;
                                        int localZ = worldZ & 31;
                                        blockChunk.setTint(localX, localZ, color);
                                        changed = true;
                                    }
                                }

                                if (changed) {
                                    chunksToUpdate.add(chunkIndex);
                                    chunksUpdated++;
                                }
                            }
                        }
                    }
                }

                for (long chunkIdx : chunksToUpdate) {
                    w.getNotificationHandler().updateChunk(chunkIdx);
                }

                p.sendMessage(LanguageManager.getMsg("region.tint-applied", "%count%", chunksUpdated));

            } catch (Exception e) {
                p.sendMessage(LanguageManager.getMsg("region.tint-error", "%error%", e.getMessage()));
                e.printStackTrace();
            }
        }
    }

    public static class ListCommand extends AbstractPlayerCommand {
        public ListCommand() { super("list", "List all regions");
            requirePermission("xqediicore.regionlist");
        }

        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef p, World w) {
            sendHeader(p);
            p.sendMessage(LanguageManager.getMsg("region.list-header"));

            Collection<DataManager.Region> regions = DataManager.getInstance().getRegions();

            if (regions.isEmpty()) {
                p.sendMessage(LanguageManager.getMsg("crates.none"));
            } else {
                for (DataManager.Region reg : regions) {
                    p.sendMessage(LanguageManager.getMsg("region.list-format", "%name%", reg.name, "%priority%", reg.priority, "%flags%", reg.flags.size()));
                }
            }
            p.sendMessage(LanguageManager.getMsg("general.empty"));
        }
    }

    public static class Pos1Command extends AbstractPlayerCommand {
        public Pos1Command() { super("pos1", "Set position 1");
            requirePermission("xqediicore.regionpos1");
        }
        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef p, World w) {
            Vector3d target = p.getTransform().getPosition();
            DataManager.UserData user = DataManager.getInstance().getUser(p.getUuid().toString());
            user.pos1 = new DataManager.SavedLocation(w.getName(), Math.floor(target.x), Math.floor(target.y), Math.floor(target.z), 0, 0);
            p.sendMessage(LanguageManager.getMsg("region.pos1", "%x%", (int)target.x, "%y%", (int)target.y, "%z%", (int)target.z));
        }
    }

    public static class Pos2Command extends AbstractPlayerCommand {
        public Pos2Command() { super("pos2", "Set position 2");
            requirePermission("xqediicore.regionpos2");
        }
        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef p, World w) {
            Vector3d target = p.getTransform().getPosition();
            DataManager.UserData user = DataManager.getInstance().getUser(p.getUuid().toString());
            user.pos2 = new DataManager.SavedLocation(w.getName(), Math.floor(target.x), Math.floor(target.y), Math.floor(target.z), 0, 0);
            p.sendMessage(LanguageManager.getMsg("region.pos2", "%x%", (int)target.x, "%y%", (int)target.y, "%z%", (int)target.z));
        }
    }

    public static class PosClearCommand extends AbstractPlayerCommand {
        public PosClearCommand() { super("posclear", "Clear selection");
            requirePermission("xqediicore.regionposclear");
        }
        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef p, World w) {
            DataManager.UserData user = DataManager.getInstance().getUser(p.getUuid().toString());
            user.pos1 = null;
            user.pos2 = null;
            p.sendMessage(LanguageManager.getMsg("region.cleared"));
        }
    }

    public static class CreateCommand extends AbstractPlayerCommand {
        public CreateCommand() { super("create", "Create region"); setAllowsExtraArguments(true);
            requirePermission("xqediicore.regioncreate");
        }
        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef p, World w) {
            String[] args = ctx.getInputString().split(" ");
            if (args.length < 3) {
                p.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rg create <name>"));
                return;
            }
            String name = args[2];
            DataManager.UserData user = DataManager.getInstance().getUser(p.getUuid().toString());

            if (user.pos1 == null || user.pos2 == null) {
                p.sendMessage(LanguageManager.getMsg("region.no-select"));
                return;
            }

            if (DataManager.getInstance().getRegion(name) != null) {
                p.sendMessage(LanguageManager.getMsg("region.exists", "%name%", name));
                return;
            }

            DataManager.getInstance().createRegion(name, user.pos1, user.pos2);
            p.sendMessage(LanguageManager.getMsg("region.created", "%name%", name));

            user.pos1 = null;
            user.pos2 = null;
        }
    }

    public static class DeleteCommand extends AbstractPlayerCommand {
        public DeleteCommand() { super("delete", "Delete region"); setAllowsExtraArguments(true);
            requirePermission("xqediicore.regiondelete");
        }
        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef p, World w) {
            String[] args = ctx.getInputString().split(" ");
            if (args.length < 3) {
                p.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rg delete <name>"));
                return;
            }
            String name = args[2];
            if (DataManager.getInstance().getRegion(name) == null) {
                p.sendMessage(LanguageManager.getMsg("region.not-found"));
                return;
            }
            DataManager.getInstance().deleteRegion(name);
            p.sendMessage(LanguageManager.getMsg("region.deleted", "%name%", name));
        }
    }

    public static class ExpandCommand extends AbstractPlayerCommand {
        public ExpandCommand() { super("expand", "Expand selection"); setAllowsExtraArguments(true);
            requirePermission("xqediicore.regionexpand");
        }
        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef p, World w) {
            String[] args = ctx.getInputString().split(" ");
            if (args.length < 4) {
                p.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rg expand <dir> <amount>"));
                return;
            }

            String dir = args[2].toLowerCase();
            int amount;
            try {
                amount = Integer.parseInt(args[3]);
            } catch (NumberFormatException e) {
                p.sendMessage(LanguageManager.getMsg("general.invalid-amount"));
                return;
            }

            DataManager.UserData user = DataManager.getInstance().getUser(p.getUuid().toString());
            if (user.pos1 == null || user.pos2 == null) {
                p.sendMessage(LanguageManager.getMsg("region.expand-select"));
                return;
            }

            double minX = Math.min(user.pos1.x, user.pos2.x);
            double minY = Math.min(user.pos1.y, user.pos2.y);
            double minZ = Math.min(user.pos1.z, user.pos2.z);
            double maxX = Math.max(user.pos1.x, user.pos2.x);
            double maxY = Math.max(user.pos1.y, user.pos2.y);
            double maxZ = Math.max(user.pos1.z, user.pos2.z);

            switch (dir) {
                case "north": case "n": minZ -= amount; break;
                case "south": case "s": maxZ += amount; break;
                case "east":  case "e": maxX += amount; break;
                case "west":  case "w": minX -= amount; break;
                case "up":    case "u": maxY += amount; break;
                case "down":  case "d": minY -= amount; break;
                case "vert": minY = 0; maxY = 256; break;
                default: p.sendMessage(LanguageManager.getMsg("economy.unknown-action")); return;
            }

            user.pos1 = new DataManager.SavedLocation(user.pos1.world, minX, minY, minZ, 0, 0);
            user.pos2 = new DataManager.SavedLocation(user.pos1.world, maxX, maxY, maxZ, 0, 0);

            p.sendMessage(LanguageManager.getMsg("region.expanded"));
        }
    }

    private static final java.util.Map<String, String> AVAILABLE_FLAGS = new java.util.LinkedHashMap<>();
    static {
        AVAILABLE_FLAGS.put("block-break", "Allow or deny breaking blocks");
        AVAILABLE_FLAGS.put("block-place", "Allow or deny placing blocks");
        AVAILABLE_FLAGS.put("deny-message", "Error message in chat");
        AVAILABLE_FLAGS.put("pvp", "Allow or deny PvP/Damage");
        AVAILABLE_FLAGS.put("interaction", "Allow or deny block interactions (F)");
        AVAILABLE_FLAGS.put("entry-command", "Command executed when entering region");
    }

    public static class FlagCommand extends AbstractPlayerCommand {
        public FlagCommand() { super("flag", "Set flags"); setAllowsExtraArguments(true);
            requirePermission("xqediicore.regionflags");
        }
        @Override
        protected void execute(CommandContext ctx, Store<EntityStore> s, Ref<EntityStore> r, PlayerRef p, World w) {
            String[] args = ctx.getInputString().split(" ");

            if (args.length < 3) {
                p.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rg flag <region> <flag> <value>"));
                return;
            }

            String rgName = args[2];
            DataManager.Region region = DataManager.getInstance().getRegion(rgName);
            if (region == null) {
                p.sendMessage(LanguageManager.getMsg("region.not-found"));
                return;
            }

            String flag = (args.length > 3) ? args[3].toLowerCase() : null;

            if (flag == null || !AVAILABLE_FLAGS.containsKey(flag)) {
                p.sendMessage(LanguageManager.getMsg("region.flag-invalid"));
                p.sendMessage(LanguageManager.getMsg("region.flag-list"));

                for (java.util.Map.Entry<String, String> entry : AVAILABLE_FLAGS.entrySet()) {
                    p.sendMessage(LanguageManager.getMsg("general.list-bullet", "%text%", entry.getKey() + " - " + entry.getValue()));
                }
                return;
            }

            if (args.length < 5) {
                p.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/rg flag " + rgName + " " + flag + " <value>"));
                return;
            }

            StringBuilder sb = new StringBuilder();
            for(int i=4; i<args.length; i++) sb.append(args[i]).append(" ");
            String value = sb.toString().trim();

            if (!flag.equalsIgnoreCase("deny-message") && !flag.equalsIgnoreCase("entry-command")) {
                String v = value.toLowerCase();
                if (!v.equals("true") && !v.equals("false") && !v.equals("allow") && !v.equals("deny")) {
                    p.sendMessage(LanguageManager.getMsg("region.flag-val-error"));
                    return;
                }
            }

            region.flags.put(flag, value);
            DataManager.getInstance().saveRegions();
            p.sendMessage(LanguageManager.getMsg("region.flag-set", "%flag%", flag, "%value%", value, "%region%", rgName));
        }
    }
}