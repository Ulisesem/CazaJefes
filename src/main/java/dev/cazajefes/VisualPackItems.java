package dev.cazajefes;

import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Stable client cosmetics. CMD leaves the ordinary item visible without the pack. */
final class VisualPackItems {
    static final int BASE = 620000;
    private static final NamespacedKey RELIC = new NamespacedKey("cazajefes", "relic_id");
    private static final NamespacedKey RARE = new NamespacedKey("cazajefes", "rare_book");
    private VisualPackItems() {}

    static int essenceVariant(String id) { return Math.floorMod(id.hashCode(), 32); }

    static ItemStack decorate(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return item;
        var meta = item.getItemMeta();
        String id = meta.getPersistentDataContainer().get(RELIC, PersistentDataType.STRING);
        String rare = meta.getPersistentDataContainer().get(RARE, PersistentDataType.STRING);
        if (id == null && rare == null) return item;
        int model = model(item.getType(), id, rare);
        if (model == 0) return item;
        // Other providers retain ownership of their model IDs.
        if (meta.hasCustomModelData() && (meta.getCustomModelData() < BASE || meta.getCustomModelData() > BASE + 999)) return item;
        meta.setCustomModelData(model);
        item.setItemMeta(meta);
        return item;
    }

    static int model(Material material, String id, String rare) {
        String key = rare != null ? rare : id == null ? "" : id;
        if (material == Material.MAGMA_CREAM) return BASE + essenceVariant(key);
        if (material == Material.BOOK || material == Material.ENCHANTED_BOOK) return BASE + 100 + essenceVariant(key);
        if (material == Material.PRISMARINE_SHARD) return BASE + 200;
        if (material == Material.COMPASS) return BASE + 201;
        if (id != null && (id.startsWith("ranged_material_") || id.startsWith("pvp_material_") || id.startsWith("esencia_"))) return BASE + 210 + essenceVariant(key) % 8;
        return 0;
    }

    static ItemStack ornament(String family) {
        var item = new ItemStack(Material.PAPER);
        var meta = item.getItemMeta();
        meta.setItemModel(new NamespacedKey("cazajefes", "boss/" + family.toLowerCase(Locale.ROOT)));
        item.setItemMeta(meta);
        return item;
    }

    static ItemStack figure(String id) {
        if(!PackFigures.supported(id))throw new IllegalArgumentException("Figura desconocida: "+id);
        var item=new ItemStack(Material.PAPER);var meta=item.getItemMeta();
        meta.setItemModel(new NamespacedKey("cazajefes","boss/figures/"+id));item.setItemMeta(meta);return item;
    }

    static ItemStack meteor(ItemStack original) {
        var item = original.clone();
        var meta = item.getItemMeta();
        meta.setItemModel(new NamespacedKey("cazajefes", "attack/meteor"));
        item.setItemMeta(meta);
        return item;
    }
}
