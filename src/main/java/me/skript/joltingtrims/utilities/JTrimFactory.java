package me.skript.joltingtrims.utilities;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemArmorTrim;
import me.skript.joltingtrims.JoltingTrims;
import me.skript.joltingtrims.data.PlayerData;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.trim.ArmorTrim;

public final class JTrimFactory {

    private static final JoltingTrims plugin = JoltingTrims.getInstance();

    // Change only the trim component, preserving the equipment model and custom item data.
    public static ItemStack preview(PlayerData data) {
        ItemStack copy = data.getEditingItem().clone();
        if (data.isRemovingTrim()) {
            copy.unsetData(DataComponentTypes.TRIM);
        } else if (data.getTrimPattern() != null && data.getTrimMaterial() != null) {
            var trim = new ArmorTrim(data.getTrimMaterial(), data.getTrimPattern());
            copy.setData(DataComponentTypes.TRIM, ItemArmorTrim.itemArmorTrim(trim).build());
        }
        return copy;
    }

    private static boolean unlocked(Player player, PlayerData data, boolean pattern) {
        ConfigurationSection options = plugin.getConfigurationFile().getConfigurationSection(pattern ? "Patterns" : "Materials");
        if (options == null) return false;
        for (String id : options.getKeys(false)) {
            var section = options.getConfigurationSection(id);
            if (!JUtil.isValidMaterial(section)) continue;
            Material type = pattern ? JUtil.getPatternMaterial(section) : Material.getMaterial(id);
            if (type == null) continue;
            boolean matches = pattern ? data.getTrimPattern().equals(JUtil.convertToTrimPattern(type))
                                      : data.getTrimMaterial().equals(JUtil.convertToTrimMaterial(type));
            if (matches) return player.hasPermission(section.getString("permission", ""));
        }
        return false;
    }

    public static void apply(Player player, PlayerData data) {
        int slot = data.getSourceSlot();
        var original = data.getEditingItem();
        if (slot < 0 || original == null || !original.equals(player.getInventory().getItem(slot))) {
            fail(player, "insert-item");
            return;
        }
        if (!data.isRemovingTrim()) {
            if (data.getTrimPattern() == null || data.getTrimMaterial() == null) {
                fail(player, data.getTrimPattern() != null ? "select-material"
                        : data.getTrimMaterial() != null ? "select-pattern" : "select-mat-and-pat");
                return;
            }
            if (!unlocked(player, data, true)) {
                fail(player, "no-permission-pattern");
                return;
            }
            if (!unlocked(player, data, false)) {
                fail(player, "no-permission-material");
                return;
            }
        }
        ItemStack result = preview(data);
        if (result.equals(original)) {
            fail(player, "select-mat-or-pat");
            return;
        }
        player.getInventory().setItem(slot, result);
        player.closeInventory();
        if (!data.isRemovingTrim()) JUtil.showToast(player);
        JUtil.playSound(player, plugin.getGeneralMenuFile().getString("apply-changes-success-sound"));
    }

    private static void fail(Player player, String message) {
        player.sendMessage(JUtil.format(plugin.getMessagesFile().getString(message)));
        JUtil.playSound(player, plugin.getGeneralMenuFile().getString("apply-changes-failure-sound"));
    }
}
