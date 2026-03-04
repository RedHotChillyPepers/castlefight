package com.frost007.mplcastlefight.utils;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

public class ItemUtils {
    public static boolean isKitItem(NamespacedKey key, ItemStack item) {
        if (item == null) return false;

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;

        PersistentDataContainer pdc = meta.getPersistentDataContainer();

        // Предполагается, что pl.KIT_ITEM_TAG — это NamespacedKey, например:
        // NamespacedKey KIT_ITEM_TAG = new NamespacedKey(plugin, "kit_item_tag");
        return pdc.getOrDefault(key, PersistentDataType.BOOLEAN, false);
    }

    public static boolean isKitItem(NamespacedKey key, @Nullable ItemStack item, Material material) {
        if (item == null) return false;
        if (item.getType() != material) return false;
        return isKitItem(key, item);
    }
}