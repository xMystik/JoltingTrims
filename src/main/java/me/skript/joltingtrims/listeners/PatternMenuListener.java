package me.skript.joltingtrims.listeners;

import me.skript.joltingtrims.data.DataManager;
import me.skript.joltingtrims.JoltingTrims;
import me.skript.joltingtrims.menus.GeneralMenu;
import me.skript.joltingtrims.menus.PatternMenu;
import me.skript.joltingtrims.utilities.JUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public class PatternMenuListener implements Listener {

    private final JoltingTrims plugin;
    private final DataManager dataManager;

    public PatternMenuListener(JoltingTrims plugin) {
        this.plugin = plugin;
        dataManager = plugin.getDataManager();

        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void onPatternMenuClick(InventoryClickEvent event) {
        var top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof PatternMenu menu) || !(event.getWhoClicked() instanceof Player player)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != top || (!event.isLeftClick() && !event.isRightClick())) return;
        int slot = event.getRawSlot();
        var config = plugin.getPatternMenuFile();
        String id = menu.optionAt(slot);
        if (id != null) {
            var option = plugin.getConfigurationFile().getConfigurationSection("Patterns." + id);
            if (!JUtil.isValidMaterial(option)) return;
            if (!player.hasPermission(option.getString("permission", ""))) {
                player.sendMessage(JUtil.format(plugin.getMessagesFile().getString("no-permission-pattern")));
                JUtil.playSound(player, config.getString("pattern-locked-sound"), 1.0f, 0.5f);
                return;
            }
            dataManager.getPlayerData(player).setTrimPattern(JUtil.getPatternMaterial(option));
            menu.setupContents();
            JUtil.playSound(player, config.getString("pattern-unlocked-sound"), 1.0f, 1.5f);
            return;
        }

        var layout = config.getConfigurationSection("Layout");
        if (layout == null) return;
        for (String name : layout.getKeys(false)) {
            var button = layout.getConfigurationSection(name);
            if (button == null || !button.getIntegerList("slots").contains(slot)
                    || "none".equalsIgnoreCase(button.getString("material"))) continue;
            String action = button.getString("type", "");
            if ("GENERAL_MENU_OPENER".equals(action)) {
                JUtil.playSound(player, config.getString("button-click-sound"), 0.5f, 1.0f);
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (player.getOpenInventory().getTopInventory().getHolder() == menu) new GeneralMenu(player).openMenu();
                });
            } else if ("CLEAR_PATTERN".equals(action)) {
                dataManager.getPlayerData(player).clearTrim();
                menu.setupContents();
                JUtil.playSound(player, config.getString("clear-pattern-sound"), 1.0f, 1.5f);
            }
            return;
        }
    }
}
