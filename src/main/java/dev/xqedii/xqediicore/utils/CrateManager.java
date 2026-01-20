package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CrateManager {
    private static final CrateManager INSTANCE = new CrateManager();
    public static CrateManager getInstance() { return INSTANCE; }

    public final Map<UUID, String> editingPlayers = new ConcurrentHashMap<>();

    private final Map<UUID, List<ItemStack>> inventoryBackups = new ConcurrentHashMap<>();

    public final Map<UUID, String> settingLocation = new ConcurrentHashMap<>();

    @SuppressWarnings("deprecation")
    public void startEditing(Player player, String crateName) {
        DataManager.Crate crate = DataManager.getInstance().getCrate(crateName);
        if (crate == null) return;

        UUID uuid = player.getUuid();
        ItemContainer container = player.getInventory().getCombinedHotbarFirst();

        List<ItemStack> backup = new ArrayList<>();

        for (int i = 0; i < container.getCapacity(); i++) {
            ItemStack stack = container.getItemStack((short) i);

            ItemStack copy = null;
            if (stack != null && !stack.isEmpty()) {
                copy = new ItemStack(
                        stack.getItemId(),
                        stack.getQuantity(),
                        stack.getDurability(),
                        stack.getMaxDurability(),
                        stack.getMetadata()
                );
            }
            backup.add(copy);

            if (stack != null && !stack.isEmpty()) {
                container.replaceItemStackInSlot((short) i, stack, null);
            }
        }

        inventoryBackups.put(uuid, backup);
        editingPlayers.put(uuid, crateName);

        for (DataManager.SavedItem savedItem : crate.items) {
            container.addItemStack(new ItemStack(savedItem.material, savedItem.amount));
        }

        player.sendMessage(LanguageManager.getMsg("crates.editing", "%crate%", crate.displayName));
        player.sendMessage(LanguageManager.getMsg("crates.editing-hint1"));
        player.sendMessage(LanguageManager.getMsg("crates.editing-hint2"));
    }

    @SuppressWarnings("deprecation")
    public void confirmEdit(Player player) {
        UUID uuid = player.getUuid();
        if (!editingPlayers.containsKey(uuid)) return;

        String crateName = editingPlayers.get(uuid);
        DataManager.Crate crate = DataManager.getInstance().getCrate(crateName);

        if (crate != null) {
            ItemContainer container = player.getInventory().getCombinedHotbarFirst();
            List<DataManager.SavedItem> newItems = new ArrayList<>();

            for (int i = 0; i < container.getCapacity(); i++) {
                ItemStack stack = container.getItemStack((short) i);
                if (stack != null && !stack.isEmpty()) {
                    newItems.add(new DataManager.SavedItem(stack.getItem().getId(), stack.getQuantity()));
                }
            }
            crate.items = newItems;
            DataManager.getInstance().saveCrate(crate);
            player.sendMessage(LanguageManager.getMsg("crates.updated", "%crate%", crate.displayName, "%amount%", newItems.size()));
        }

        restoreInventory(player);
    }

    @SuppressWarnings("deprecation")
    public void cancelEdit(Player player) {
        if (!editingPlayers.containsKey(player.getUuid())) return;
        player.sendMessage(LanguageManager.getMsg("crates.edit-cancel"));
        restoreInventory(player);
    }

    @SuppressWarnings("deprecation")
    private void restoreInventory(Player player) {
        UUID uuid = player.getUuid();
        ItemContainer container = player.getInventory().getCombinedHotbarFirst();
        List<ItemStack> backup = inventoryBackups.get(uuid);

        if (backup != null) {
            for (int i = 0; i < container.getCapacity(); i++) {
                if (i >= backup.size()) break;

                ItemStack current = container.getItemStack((short) i);
                ItemStack original = backup.get(i);

                container.replaceItemStackInSlot((short) i, current, original);
            }
        }

        editingPlayers.remove(uuid);
        inventoryBackups.remove(uuid);
    }
}