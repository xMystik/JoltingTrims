package me.skript.joltingtrims.listeners;

import me.skript.joltingtrims.data.DataManager;
import me.skript.joltingtrims.JoltingTrims;
import me.skript.joltingtrims.menus.GeneralMenu;
import me.skript.joltingtrims.menus.MaterialMenu;
import me.skript.joltingtrims.menus.PatternMenu;
import me.skript.joltingtrims.utilities.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;

public class GeneralMenuListener implements Listener {

    private final JoltingTrims plugin;
    private final DataManager dataManager;

    public GeneralMenuListener(JoltingTrims plugin) {
        this.plugin = plugin;
        dataManager = plugin.getDataManager();

        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    private boolean trimMenu(Inventory inventory) {
        var holder = inventory.getHolder();
        return holder instanceof GeneralMenu || holder instanceof PatternMenu || holder instanceof MaterialMenu;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (trimMenu(event.getView().getTopInventory())) event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!trimMenu(event.getInventory()) || !(event.getPlayer() instanceof Player player)) return;
        if (event.getReason() == InventoryCloseEvent.Reason.OPEN_NEW) {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!trimMenu(player.getOpenInventory().getTopInventory())) dataManager.clearPlayerData(player);
            });
        } else {
            dataManager.clearPlayerData(player);
        }
    }

    @EventHandler
    public void onGeneralMenuClick(InventoryClickEvent event) {
        var top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof GeneralMenu menu) || !(event.getWhoClicked() instanceof Player player)) return;
        event.setCancelled(true);
        if (!event.isLeftClick() && !event.isRightClick()) return;
        int slot = event.getSlot();
        if (event.getClickedInventory() == event.getView().getBottomInventory()) {
            var armor = event.getCurrentItem();
            if (armor == null || armor.getAmount() != 1 || !JUtil.isArmorPiece(armor.getType())) return;
            var data = dataManager.getPlayerData(player);
            if (data.getEditingItem() != null) dataManager.clearPlayerData(player);
            dataManager.getPlayerData(player).selectArmor(slot, armor);
            menu.setupContents();
            clickSound(player);
            return;
        }
        if (event.getClickedInventory() != top) return;
        if (slot == plugin.getGeneralMenuFile().getInt("item-slot")) {
            dataManager.clearPlayerData(player);
            menu.setupContents();
            clickSound(player);
            return;
        }
        var layout = plugin.getGeneralMenuFile().getConfigurationSection("Layout");
        if (layout == null) return;
        for (String id : layout.getKeys(false)) {
            var button = layout.getConfigurationSection(id);
            if (button == null || !button.getIntegerList("slots").contains(slot)
                    || "none".equalsIgnoreCase(button.getString("material"))) continue;
            String type = button.getString("type", "");
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.getOpenInventory().getTopInventory().getHolder() != menu) return;
                switch (type) {
                    case "MATERIAL_MENU_OPENER" -> new MaterialMenu(player).openMenu();
                    case "PATTERN_MENU_OPENER" -> new PatternMenu(player).openMenu();
                    case "FINALIZE_CHANGES" -> {
                        JTrimFactory.apply(player, dataManager.getPlayerData(player));
                        return;
                    }
                    default -> { return; }
                }
                clickSound(player);
            });
            return;
        }
    }

    private void clickSound(Player player) {
        JUtil.playSound(player, plugin.getGeneralMenuFile().getString("button-click-sound"), 0.5f, 1.0f);
    }
}
