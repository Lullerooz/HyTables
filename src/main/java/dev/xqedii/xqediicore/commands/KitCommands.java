package dev.xqedii.xqediicore.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.Inventory;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.server.core.entity.ItemUtils;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.xqedii.xqediicore.utils.ColorUtil;
import dev.xqedii.xqediicore.utils.DataManager;
import dev.xqedii.xqediicore.utils.LanguageManager;

import java.util.ArrayList;
import java.util.List;

public class KitCommands {

    public static class KitCommand extends AbstractPlayerCommand {
        public KitCommand(String name) {
            super(name, "Kit management");
            requirePermission("xqediicore.kit.command");
            setAllowsExtraArguments(true);
            this.addSubCommand(new CreateCommand());
            this.addSubCommand(new ClaimCommand());
            this.addSubCommand(new EditCommand());
            this.addSubCommand(new DeleteCommand());
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef player, World world) {
            String[] args = context.getInputString().split("\\s+");

            if (args.length == 1) {
                Player playerComp = store.getComponent(ref, Player.getComponentType());
                if (playerComp != null) {
                    dev.xqedii.xqediicore.gui.KitGUI gui = new dev.xqedii.xqediicore.gui.KitGUI(player);
                    playerComp.getPageManager().openCustomPage(ref, store, gui);
                }
                return;
            }
            player.sendMessage(LanguageManager.getMsg("kits.unknown-sub"));
        }
    }
    public static class DeleteCommand extends AbstractPlayerCommand {
        public DeleteCommand() {
            super("delete", "Deletes a kit");
            requirePermission("xqediicore.kit.delete");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, World world) {
            String[] args = context.getInputString().split("\\s+");
            if (args.length < 3) {
                playerRef.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/kit delete <name>"));
                return;
            }
            String kitName = args[2];

            if (DataManager.getInstance().getKit(kitName) == null) {
                playerRef.sendMessage(LanguageManager.getMsg("kits.not-exist", "%kit%", kitName));
                return;
            }

            DataManager.getInstance().deleteKit(kitName);
            playerRef.sendMessage(LanguageManager.getMsg("kits.deleted", "%kit%", kitName));
        }
    }
    public static class ClaimCommand extends AbstractPlayerCommand {
        public ClaimCommand() {
            super("claim", "Claim a kit");
            requirePermission("xqediicore.kit.claim");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, World world) {
            String[] args = context.getInputString().split("\\s+");
            if (args.length < 3) {
                playerRef.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/kit claim <name>"));
                return;
            }
            claimKit(playerRef, store, ref, args[2]);
        }
    }
    public static void claimKit(PlayerRef playerRef, Store<EntityStore> store, Ref<EntityStore> ref, String kitName) {
        DataManager.Kit kit = DataManager.getInstance().getKit(kitName);
        if (kit == null) {
            playerRef.sendMessage(LanguageManager.getMsg("kits.not-exist", "%kit%", kitName));
            return;
        }

        String uuid = playerRef.getUuid().toString();
        boolean isAdmin = DataManager.getInstance().hasPermission(uuid, "xqediicore.admin");

        // Permission key may be overridden in kits.yml (useful for ordered ids like "01_peasant").
        String permKey = (kit.permissionKey != null && !kit.permissionKey.trim().isEmpty())
                ? kit.permissionKey.trim()
                : kit.name;

        if (!isAdmin && !DataManager.getInstance().hasPermission(uuid, "xqediicore.kitaccess." + permKey)) {
            playerRef.sendMessage(LanguageManager.getMsg("kits.no-perm"));
            return;
        }

        DataManager.UserData userData = DataManager.getInstance().getUser(uuid);
        if (!isAdmin) {
            long lastUsed = userData.kitCooldowns.getOrDefault(kitName.toLowerCase(), 0L);
            long cooldownEnd = lastUsed + (kit.cooldown * 1000);
            long remaining = cooldownEnd - System.currentTimeMillis();

            if (remaining > 0) {
                long secondsLeft = remaining / 1000;
                playerRef.sendMessage(LanguageManager.getMsg("kits.cooldown", "%time%", secondsLeft));
                return;
            }
        }

        Player playerComp = store.getComponent(ref, Player.getComponentType());
        if (playerComp == null) return;
        com.hypixel.hytale.server.core.inventory.Inventory inventory = playerComp.getInventory();

        for (DataManager.SavedItem savedItem : kit.items) {
            com.hypixel.hytale.server.core.inventory.ItemStack stack = new com.hypixel.hytale.server.core.inventory.ItemStack(savedItem.material, savedItem.amount);
            if (inventory.getCombinedHotbarFirst().addItemStack(stack).getRemainder() != null) {
                ItemUtils.dropItem(ref, stack, store);
            }
        }

        userData.kitCooldowns.put(kitName.toLowerCase(), System.currentTimeMillis());
        DataManager.getInstance().saveUser(uuid);

        String receivedName = (kit.displayName != null && !kit.displayName.trim().isEmpty())
                ? kit.displayName.trim()
                : kit.name;
        playerRef.sendMessage(LanguageManager.getMsg("kits.received", "%kit%", receivedName));
    }

    public static class CreateCommand extends AbstractPlayerCommand {
        public CreateCommand() {
            super("create", "Create a kit from inventory");
            requirePermission("xqediicore.kit.create");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, World world) {
            String[] args = context.getInputString().split("\\s+");
            if (args.length < 3) {
                playerRef.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/kit create <name>"));
                return;
            }
            String kitName = args[2];

            if (DataManager.getInstance().getKit(kitName) != null) {
                playerRef.sendMessage(LanguageManager.getMsg("kits.exists"));
                return;
            }

            saveKitFromInventory(store, ref, playerRef, kitName);
        }
    }

    public static class EditCommand extends AbstractPlayerCommand {
        public EditCommand() {
            super("edit", "Edit a kit using current inventory");
            requirePermission("xqediicore.kit.edit");
            setAllowsExtraArguments(true);
        }

        @Override
        protected void execute(CommandContext context, Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, World world) {
            String[] args = context.getInputString().split("\\s+");
            if (args.length < 3) {
                playerRef.sendMessage(LanguageManager.getMsg("general.usage", "%usage%", "/kit edit <name>"));
                return;
            }
            String kitName = args[2];

            if (DataManager.getInstance().getKit(kitName) == null) {
                playerRef.sendMessage(LanguageManager.getMsg("kits.not-exist", "%kit%", kitName));
                return;
            }

            saveKitFromInventory(store, ref, playerRef, kitName);
        }
    }

    private static void saveKitFromInventory(Store<EntityStore> store, Ref<EntityStore> ref, PlayerRef playerRef, String name) {
        Player playerComp = store.getComponent(ref, Player.getComponentType());
        if (playerComp == null) return;
        Inventory inventory = playerComp.getInventory();
        if (inventory == null) return;

        List<DataManager.SavedItem> items = new ArrayList<>();

        collectFromContainer(inventory.getHotbar(), items);
        collectFromContainer(inventory.getStorage(), items);
        collectFromContainer(inventory.getArmor(), items);
        collectFromContainer(inventory.getUtility(), items);

        if (items.isEmpty()) {
            playerRef.sendMessage(LanguageManager.getMsg("kits.empty"));
            return;
        }

        DataManager.getInstance().createKit(name, items);
        playerRef.sendMessage(LanguageManager.getMsg("kits.saved", "%kit%", name, "%amount%", items.size()));
    }

    private static void collectFromContainer(ItemContainer container, List<DataManager.SavedItem> items) {
        if (container == null) return;
        int capacity = container.getCapacity();
        for (int i = 0; i < capacity; i++) {
            ItemStack stack = container.getItemStack((short) i);

            if (stack != null && !stack.isEmpty()) {
                String id = stack.getItemId();
                if (id.startsWith("EditorTool_") || id.startsWith("Editor_") || id.startsWith("Debug_")) continue;

                items.add(new DataManager.SavedItem(stack.getItemId(), stack.getQuantity()));
            }
        }
    }
}