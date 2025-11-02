package com.gmail.bobason01.questmanager.managers;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.ChatColor;

import java.util.List;
import java.util.stream.Collectors;

/**
 * ThemeManager
 * GUI 전역 시각 테마 / 아이콘 설정 로더
 * - gui_icons.yml 기반
 * - CustomModelData 지원
 * - 이름/로어 커스텀
 */
public final class ThemeManager {

    private final YamlConfiguration cfg;

    public ThemeManager(YamlConfiguration cfg) {
        this.cfg = cfg;
    }

    public ItemStack icon(String key, String name) {
        return icon(key, name, List.of());
    }

    public ItemStack icon(String key, String name, List<String> lore) {
        String path = "icons." + key;
        String matName = cfg.getString(path + ".material", "STONE");
        int model = cfg.getInt(path + ".model", 0);
        Material mat = Material.matchMaterial(matName.toUpperCase());
        if (mat == null) mat = Material.STONE;

        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
        if (!lore.isEmpty())
            im.setLore(lore.stream()
                    .map(s -> ChatColor.translateAlternateColorCodes('&', s))
                    .collect(Collectors.toList()));
        if (model > 0)
            im.setCustomModelData(model);
        it.setItemMeta(im);
        return it;
    }

    public ItemStack simple(String key) {
        String path = "icons." + key;
        String name = ChatColor.translateAlternateColorCodes('&',
                cfg.getString(path + ".name", "&7" + key));
        String matName = cfg.getString(path + ".material", "STONE");
        int model = cfg.getInt(path + ".model", 0);
        Material mat = Material.matchMaterial(matName.toUpperCase());
        if (mat == null) mat = Material.STONE;
        ItemStack it = new ItemStack(mat);
        ItemMeta im = it.getItemMeta();
        im.setDisplayName(name);
        if (model > 0) im.setCustomModelData(model);
        it.setItemMeta(im);
        return it;
    }
}
